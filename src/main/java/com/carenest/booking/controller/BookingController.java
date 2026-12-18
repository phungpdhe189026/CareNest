package com.carenest.booking.controller;

import com.carenest.loyalty.controller.LoyaltyView;
import com.carenest.loyalty.service.LoyaltyService;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.booking.service.BookingService;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.CareRecipient;
import com.carenest.common.entity.Service;
import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.GeoUtil;
import com.carenest.management.dao.ServiceDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.LinkedHashSet;
import jakarta.servlet.http.HttpSession;

/**
 * Handles Be-style Booking creation ({@code INSTANT} immediate scan vs {@code SCHEDULED} open marketplace),
 * caregiver replacement, rescanning, cancellation (external refund), and payment method choice.
 */
@WebServlet(name = "BookingController", urlPatterns = {"/customer/booking"})
public class BookingController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();
    private final BookingService bookingService = new BookingService();

    // Nhận GET /customer/booking -> gọi bookingService.loadBookingFormData() lấy dịch vụ & người thân -> forward sang booking.jsp
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "CUSTOMER", "FAMILY", "ELDERLY");
        if (user == null) {
            return;
        }
        try {
            request.setAttribute("currentUser", user);
            String action = request.getParameter("action");
            String bookingIdParam = request.getParameter("bookingId");
            if ("status".equals(action) && bookingIdParam != null && !bookingIdParam.isBlank()) {
                int bookingId;
                try {
                    bookingId = Integer.parseInt(bookingIdParam.trim());
                } catch (NumberFormatException e) {
                    response.setContentType("application/json; charset=UTF-8");
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.getWriter().write("{\"error\":\"invalid_booking_id\"}");
                    return;
                }
                Booking b = bookingDAO.getBookingById(bookingId);
                response.setContentType("application/json; charset=UTF-8");
                if (!isOwner(b, user)) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.getWriter().write("{\"error\":\"forbidden\"}");
                    return;
                }
                StringBuilder json = new StringBuilder("{");
                json.append("\"bookingStatus\":\"").append(escapeJson(b.getBookingStatus())).append("\",");
                json.append("\"cancelReason\":\"").append(escapeJson(b.getCancelReason())).append("\",");
                json.append("\"evvOtp\":\"").append(escapeJson(b.getEvvOtp())).append("\"");
                if (b.getCaregiverId() != null) {
                    Map<String, Object> cg = bookingDAO.getCaregiverInfoById(b.getCaregiverId());
                    if (cg != null) {
                        json.append(",\"caregiver\":{");
                        json.append("\"fullName\":\"").append(escapeJson(String.valueOf(cg.get("fullName")))).append("\",");
                        json.append("\"phone\":\"").append(escapeJson(String.valueOf(cg.get("phone")))).append("\",");
                        json.append("\"ratingAvg\":\"").append(escapeJson(String.valueOf(cg.get("ratingAvg")))).append("\",");
                        json.append("\"totalReviews\":").append(cg.get("totalReviews")).append(",");
                        json.append("\"experienceYears\":").append(cg.get("experienceYears")).append(",");
                        json.append("\"bio\":\"").append(escapeJson(String.valueOf(cg.get("bio")))).append("\"");
                        json.append("}");
                    }
                }
                json.append("}");
                response.getWriter().write(json.toString());
                return;
            }
            if (bookingIdParam != null && !bookingIdParam.isBlank()) {
                try {
                    int bookingId = Integer.parseInt(bookingIdParam.trim());
                    Booking b = bookingDAO.getBookingById(bookingId);
                    if (isOwner(b, user)) {
                        Service service = bookingService.getActiveServiceById(b.getServiceId());
                        forwardConfirmView(request, response, b, service);
                        return;
                    }
                } catch (NumberFormatException ignored) {
                    response.sendRedirect(request.getContextPath() + "/customer/appointments?error=invalid_booking");
                    return;
                }
            }
            // Each rendered form owns a unique booking code, including forms in different tabs.
            String code = "BK-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
            HttpSession session = request.getSession();
            synchronized (session) {
                var forms = bookingForms(session);
                if (forms.size() >= 32) forms.remove(forms.iterator().next());
                forms.add(code);
            }
            request.setAttribute("bookingCode", code);
            LoyaltyView.load(request, user.getUserId(), null);
            Map<String, Object> formData = bookingService.loadBookingFormData(user);
            formData.forEach(request::setAttribute);
            request.getRequestDispatcher("/WEB-INF/views/customer/booking.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Failed to load booking page", e);
        }
    }

    // Nhận POST /customer/booking -> điều phối theo action (create, change_caregiver, rescan, cancel, confirm_caregiver, choose_payment)
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(request, response, "CUSTOMER", "FAMILY", "ELDERLY");
        if (user == null) {
            return;
        }
        String action = request.getParameter("action");
        try {
            if ("create".equals(action)) {
                handleCreateBooking(request, response, user);
            } else if ("change_caregiver".equals(action)) {
                handleChangeCaregiver(request, response, user);
            } else if ("rescan".equals(action)) {
                handleRescan(request, response, user);
            } else if ("cancel".equals(action)) {
                handleCancelBooking(request, response, user);
            } else if ("confirm_caregiver".equals(action)) {
                handleConfirmCaregiver(request, response, user);
            } else if ("choose_payment".equals(action)) {
                handleChoosePayment(request, response, user);
            } else {
                response.sendRedirect(request.getContextPath() + "/customer/booking");
            }
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", "Thông tin đơn hoặc số điểm đã thay đổi. Vui lòng kiểm tra trước khi xác nhận lại.");
            if ("choose_payment".equals(action)) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments?payment=changed");
            } else doGet(request, response);
        } catch (SQLException e) {
            throw new ServletException("Error processing booking action: " + action, e);
        }
    }

    @SuppressWarnings("unchecked")
    private static LinkedHashSet<String> bookingForms(HttpSession session) {
        var codes = (LinkedHashSet<String>) session.getAttribute("bookingForms");
        if (codes == null) {
            codes = new LinkedHashSet<>();
            session.setAttribute("bookingForms", codes);
        }
        return codes;
    }

    private void handleCreateBooking(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws SQLException, ServletException, IOException {
        int serviceId;
        try {
            serviceId = Integer.parseInt(request.getParameter("serviceId"));
        } catch (Exception e) {
            request.setAttribute("error", "Vui lòng chọn dịch vụ hợp lệ.");
            doGet(request, response);
            return;
        }
        Service service = bookingService.getActiveServiceById(serviceId);
        if (service == null) {
            request.setAttribute("error", "Dịch vụ không tồn tại hoặc đã tạm ngưng.");
            doGet(request, response);
            return;
        }

        String code = request.getParameter("bookingCode");
        HttpSession session = request.getSession();
        synchronized (session) {
            if (!bookingForms(session).remove(code)) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments?booking=duplicate");
                return;
            }
        }

        String rawMode = request.getParameter("bookingMode");
        boolean isInstant = BookingDAO.MODE_INSTANT.equalsIgnoreCase(rawMode) || "NOW".equalsIgnoreCase(rawMode);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime;

        if (isInstant) {
            startTime = now;
        } else {
            String rawStart = request.getParameter("startTime");
            if (rawStart == null || rawStart.isBlank()) {
                request.setAttribute("error", "Vui lòng chọn thời gian bắt đầu cho lịch đặt trước.");
                doGet(request, response);
                return;
            }
            try {
                startTime = LocalDateTime.parse(rawStart.trim());
            } catch (DateTimeParseException ex) {
                request.setAttribute("error", "Định dạng thời gian bắt đầu không hợp lệ.");
                doGet(request, response);
                return;
            }
            if (startTime.isBefore(now.plusMinutes(5))) {
                request.setAttribute("error", "Lịch đặt trước cần cách hiện tại ít nhất 5 phút. Vui lòng chọn Đặt ngay nếu cần chăm sóc tức thì.");
                doGet(request, response);
                return;
            }
        }
        LocalDateTime endTime = startTime.plusMinutes(Math.round(service.getDurationHours() * 60));

        String rawPickupAddress = request.getParameter("pickupAddress");
        String pickupAddress = rawPickupAddress != null ? rawPickupAddress.trim() : "";
        if (pickupAddress.isEmpty()) {
            request.setAttribute("error", "Vui lòng nhập địa chỉ chăm sóc hợp lệ (không để trống hoặc chỉ chứa khoảng trắng).");
            doGet(request, response);
            return;
        }
        if (pickupAddress.length() > 255) {
            request.setAttribute("error", "Địa chỉ chăm sóc không được vượt quá 255 ký tự.");
            doGet(request, response);
            return;
        }

        String contactName = request.getParameter("contactName") != null ? request.getParameter("contactName").trim() : "";
        String contactPhone = request.getParameter("contactPhone") != null ? request.getParameter("contactPhone").trim() : "";
        String contactEmail = request.getParameter("contactEmail") != null ? request.getParameter("contactEmail").trim() : "";
        if (contactName.isEmpty()) {
            contactName = user.getFullName();
        }
        if (contactPhone.isEmpty()) {
            contactPhone = user.getPhone();
        }
        if (!contactPhone.matches("^0\\d{9}$")) {
            request.setAttribute("error", "Số điện thoại liên hệ phải gồm 10 chữ số và bắt đầu bằng số 0.");
            doGet(request, response);
            return;
        }
        if (!contactEmail.isEmpty() && !contactEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            request.setAttribute("error", "Email liên hệ không hợp lệ.");
            doGet(request, response);
            return;
        }

        CareRecipient recipient;
        if ("FAMILY".equalsIgnoreCase(user.getRole())) {
            int recipientId;
            try {
                recipientId = Integer.parseInt(request.getParameter("recipientId"));
            } catch (Exception e) {
                request.setAttribute("error", "Vui lòng chọn người thân cần chăm sóc.");
                doGet(request, response);
                return;
            }
            recipient = bookingDAO.getRecipientById(recipientId);
            if (recipient == null || recipient.getGuardianUserId() == null
                    || recipient.getGuardianUserId() != user.getUserId()) {
                request.setAttribute("error", "Không tìm thấy hồ sơ người thân hợp lệ.");
                doGet(request, response);
                return;
            }
        } else {
            recipient = bookingDAO.getRecipientByElderlyUser(user.getUserId());
            if (recipient == null) {
                recipient = bookingDAO.createDefaultRecipientForElderly(
                        user.getUserId(), contactName, contactPhone, pickupAddress);
            }
        }
        if (recipient == null) {
            request.setAttribute("error", "Không tìm thấy thông tin người được chăm sóc.");
            doGet(request, response);
            return;
        }

        Booking b = new Booking();
        b.setBookingCode(code);
        b.setBookingMode(isInstant ? BookingDAO.MODE_INSTANT : BookingDAO.MODE_SCHEDULED);
        b.setCreatorUserId(user.getUserId());
        b.setPayerUserId(user.getUserId());
        b.setRecipientId(recipient.getRecipientId());
        b.setServiceId(serviceId);
        b.setStartTime(startTime);
        b.setEndTime(endTime);
        if (isInstant) {
            b.setSearchExpiresAt(now.plusMinutes(bookingDAO.getInstantSearchTimeoutMinutes()));
        }
        b.setPickupAddress(pickupAddress);
        Double reqLat = GeoUtil.parseCoordinate(request.getParameter("pickupLat"));
        Double reqLng = GeoUtil.parseCoordinate(request.getParameter("pickupLng"));
        boolean hasBrowserGps = GeoUtil.isValidCoordinates(reqLat, reqLng);
        b.setPickupLat(hasBrowserGps ? reqLat : recipient.getLat());
        b.setPickupLng(hasBrowserGps ? reqLng : recipient.getLng());
        b.setTotalAmount(service.getBasePrice());
        String paymentMethod = request.getParameter("paymentMethod");
        if (!"PAY_NOW".equals(paymentMethod) && !"PAY_LATER".equals(paymentMethod)) {
            paymentMethod = "PAY_LATER";
        }
        b.setPaymentMethod(paymentMethod);

        int bookingId = bookingDAO.createBooking(b, LoyaltyView.choice(request, user.getUserId()));

        if ("PAY_LATER".equals(paymentMethod) || b.getTotalAmount().signum() == 0) {
            Booking activated = bookingDAO.getBookingById(bookingId);
            forwardConfirmView(request, response, activated, service);
        } else {
            response.sendRedirect(request.getContextPath() + "/payment/vnpay/create?bookingId=" + bookingId);
        }
    }

    private void handleChangeCaregiver(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws SQLException, ServletException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        String from = request.getParameter("from");
        Booking b = bookingDAO.getBookingById(bookingId);
        if (!isOwner(b, user) || (!"CONFIRMED".equals(b.getBookingStatus()) && !"WAIT_REPLACEMENT_CONFIRM".equals(b.getBookingStatus()))) {
            response.sendRedirect(request.getContextPath() + ("appointments".equals(from) ? "/customer/appointments" : "/customer/booking"));
            return;
        }
        if (b.getCaregiverId() != null) {
            bookingDAO.releaseCaregiverAndReopen(bookingId, b.getCaregiverId(), "CUSTOMER_CHANGED");
        }
        if ("appointments".equals(from)) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments?caregiverChanged=1");
            return;
        }
        Booking updated = bookingDAO.getBookingById(bookingId);
        forwardConfirmView(request, response, updated, serviceDAO.getServiceById(updated.getServiceId()));
    }

    private void handleRescan(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws SQLException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        Booking b = bookingDAO.getBookingById(bookingId);
        if (!isOwner(b, user)) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments");
            return;
        }
        Map<String, Object> matched = bookingDAO.scanAndAssignInstantBooking(bookingId);
        response.sendRedirect(request.getContextPath() + "/customer/appointments?rescanned="
                + (matched != null ? "matched" : "searching"));
    }

    private void handleCancelBooking(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws SQLException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        String from = request.getParameter("from");
        String reason = request.getParameter("reason");
        String safeReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Customer cancelled";
        if (safeReason.length() > 255) {
            safeReason = safeReason.substring(0, 255);
        }
        boolean cancelled = bookingDAO.cancelBooking(bookingId, user.getUserId(), safeReason);
        Booking after = bookingDAO.getBookingById(bookingId);
        boolean refundRequired = cancelled && after != null && "REFUND_REQUIRED".equals(after.getPaymentStatus());
        String target = "appointments".equals(from) ? "/customer/appointments" : "/customer/booking";
        response.sendRedirect(request.getContextPath() + target + "?cancelled=" + (cancelled ? "1" : "0")
                + (refundRequired ? "&refundRequired=1" : ""));
    }

    private void handleConfirmCaregiver(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws SQLException, ServletException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        Booking b = bookingDAO.getBookingById(bookingId);
        if (!isOwner(b, user)) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments");
            return;
        }
        LoyaltyView.load(request, user.getUserId(), bookingId);
        request.setAttribute("booking", b);
        request.setAttribute("service", serviceDAO.getServiceById(b.getServiceId()));
        request.getRequestDispatcher("/WEB-INF/views/customer/booking-payment.jsp").forward(request, response);
    }

    private void handleChoosePayment(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws SQLException, ServletException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        Booking existing = bookingDAO.getBookingById(bookingId);
        if (!isOwner(existing, user)) {
            response.sendRedirect(request.getContextPath() + "/customer/appointments");
            return;
        }
        String method = request.getParameter("paymentMethod");

        var choice = LoyaltyView.choice(request, user.getUserId());
        boolean later = "PAY_LATER".equals(method);
        if (later && !"PENDING_PAYMENT".equals(existing.getBookingStatus())) throw LoyaltyService.invalid();
        if (choice.points() > 0) {
            Booking saved = bookingDAO.applyPoints(bookingId, choice, later);
            if (saved.getTotalAmount().signum() == 0 || later) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments");
                return;
            }
        }
        if (later) {
            com.carenest.payment.dao.PaymentDAO.cancelPendingVnpay(bookingId);
            Booking b = bookingDAO.activateBookingAfterPaymentChoice(bookingId, false);
            if ("appointments".equals(request.getParameter("from"))) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments?payment=pay_later_success");
            } else {
                forwardConfirmView(request, response, b, serviceDAO.getServiceById(b.getServiceId()));
            }
        } else {
            response.sendRedirect(request.getContextPath() + "/payment/vnpay/create?bookingId=" + bookingId);
        }
    }

    private void forwardConfirmView(HttpServletRequest request, HttpServletResponse response,
                                    Booking booking, Service service) throws SQLException, ServletException, IOException {
        request.setAttribute("booking", booking);
        request.setAttribute("service", service);
        if (booking != null && booking.getCaregiverId() != null) {
            request.setAttribute("assignedCaregiver", bookingDAO.getCaregiverInfoById(booking.getCaregiverId()));
        }
        request.getRequestDispatcher("/WEB-INF/views/customer/booking-confirm.jsp").forward(request, response);
    }

    private String escapeJson(String s) {
        if (s == null || "null".equals(s)) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private boolean isOwner(Booking b, UserSessionDTO user) {
        return b != null && (b.getCreatorUserId() == user.getUserId() || b.getPayerUserId() == user.getUserId());
    }

    private UserSessionDTO getSessionUser(HttpServletRequest request) {
        return request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
    }
}
