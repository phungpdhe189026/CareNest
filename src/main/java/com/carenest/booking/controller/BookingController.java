package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.CareRecipient;
import com.carenest.common.entity.Service;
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

/**
 * Handles Be-style Booking creation ({@code INSTANT} immediate scan vs {@code SCHEDULED} open marketplace),
 * caregiver replacement, rescanning, cancellation (external refund), and payment method choice.
 */
@WebServlet(name = "BookingController", urlPatterns = {"/customer/booking"})
public class BookingController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = getSessionUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        try {
            request.setAttribute("currentUser", user);
            request.setAttribute("categories", serviceDAO.getDistinctCategories());
            request.setAttribute("services", serviceDAO.getAllActiveServices());
            if ("FAMILY".equalsIgnoreCase(user.getRole())) {
                List<CareRecipient> recipients = bookingDAO.getRecipientsByGuardian(user.getUserId());
                request.setAttribute("recipients", recipients);
            } else {
                CareRecipient selfRecipient = bookingDAO.getRecipientByElderlyUser(user.getUserId());
                request.setAttribute("selfRecipient", selfRecipient);
            }
            request.getRequestDispatcher("/WEB-INF/views/customer/booking.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Failed to load booking page", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = getSessionUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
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
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Error processing booking action: " + action, e);
        }
    }

    private void handleCreateBooking(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws SQLException, ServletException, IOException {
        int serviceId = Integer.parseInt(request.getParameter("serviceId"));
        Service service = serviceDAO.getServiceById(serviceId);
        if (service == null) {
            request.setAttribute("error", "Dịch vụ không tồn tại.");
            doGet(request, response);
            return;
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
        LocalDateTime endTime = startTime.plusHours(service.getDurationHours());

        CareRecipient recipient;
        if ("FAMILY".equalsIgnoreCase(user.getRole())) {
            int recipientId = Integer.parseInt(request.getParameter("recipientId"));
            recipient = bookingDAO.getRecipientById(recipientId);
        } else {
            recipient = bookingDAO.getRecipientByElderlyUser(user.getUserId());
            if (recipient == null) {
                String address = request.getParameter("pickupAddress");
                recipient = bookingDAO.createDefaultRecipientForElderly(
                        user.getUserId(), user.getFullName(), user.getPhone(), address);
            }
        }
        if (recipient == null) {
            request.setAttribute("error", "Không tìm thấy thông tin người được chăm sóc.");
            doGet(request, response);
            return;
        }

        Booking b = new Booking();
        b.setBookingCode("BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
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
        String pickupAddress = request.getParameter("pickupAddress");
        b.setPickupAddress(pickupAddress != null && !pickupAddress.isBlank() ? pickupAddress.trim() : recipient.getAddress());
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

        int bookingId = bookingDAO.createBooking(b);

        if ("PAY_LATER".equals(paymentMethod)) {
            Booking activated = bookingDAO.activateBookingAfterPaymentChoice(bookingId, false);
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
        boolean cancelled = bookingDAO.cancelBooking(bookingId, user.getUserId(),
                (reason != null && !reason.isBlank()) ? reason.trim() : "Customer cancelled");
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

        if ("PAY_LATER".equals(method)) {
            Booking b = bookingDAO.activateBookingAfterPaymentChoice(bookingId, false);
            forwardConfirmView(request, response, b, serviceDAO.getServiceById(b.getServiceId()));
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

    private boolean isOwner(Booking b, UserSessionDTO user) {
        return b != null && (b.getCreatorUserId() == user.getUserId() || b.getPayerUserId() == user.getUserId());
    }

    private UserSessionDTO getSessionUser(HttpServletRequest request) {
        return request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
    }
}
