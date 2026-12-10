package com.carenest.booking.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Booking;
import com.carenest.common.entity.CareRecipient;
import com.carenest.common.entity.Service;
import com.carenest.management.dao.ServiceDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles Booking creation (Elderly & Family), random Caregiver assignment,
 * Change Caregiver, Cancel, Confirm, and Payment Method selection (Pay Now / Pay Later).
 */
@WebServlet(name = "BookingController", urlPatterns = {"/customer/booking"})
public class BookingController extends HttpServlet {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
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
        UserSessionDTO user = request.getSession(false) != null
                ? (UserSessionDTO) request.getSession(false).getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        String action = request.getParameter("action");
        try {
            if ("create".equals(action)) {
                handleCreateBooking(request, response, user);
            } else if ("cancel".equals(action)) {
                handleCancelBooking(request, response);
            } else if ("confirm_caregiver".equals(action)) {
                handleConfirmCaregiver(request, response);
            } else if ("choose_payment".equals(action)) {
                handleChoosePayment(request, response);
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
        String bookingMode = request.getParameter("bookingMode");
        boolean isFutureBooking = "FUTURE".equalsIgnoreCase(bookingMode);
        LocalDateTime startTime;
        if (isFutureBooking) {
            startTime = LocalDateTime.parse(request.getParameter("startTime"));
            if (startTime.isBefore(LocalDateTime.now())) {
                request.setAttribute("error", "Thời gian bắt đầu không thể ở trong quá khứ.");
                doGet(request, response);
                return;
            }
        } else {
            startTime = LocalDateTime.now();
        }

        Service service = serviceDAO.getServiceById(serviceId);
        if (service == null) {
            request.setAttribute("error", "Dịch vụ không tồn tại.");
            doGet(request, response);
            return;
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

        Map<String, Object> assignedCg = null;
        if (!isFutureBooking) {
            assignedCg = bookingDAO.findRandomAvailableCaregiver(
                    serviceId, Timestamp.valueOf(startTime), Timestamp.valueOf(endTime), null);
            if (assignedCg == null) {
                request.setAttribute("error", "Hiện không có Caregiver phù hợp rảnh trong khung giờ này.");
                doGet(request, response);
                return;
            }
        }

        Booking b = new Booking();
        b.setBookingCode("BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        b.setCreatorUserId(user.getUserId());
        b.setPayerUserId(user.getUserId());
        b.setRecipientId(recipient.getRecipientId());
        b.setServiceId(serviceId);
        b.setCaregiverId(assignedCg != null ? (Integer) assignedCg.get("caregiverId") : null);
        b.setStartTime(startTime);
        b.setEndTime(endTime);
        String pickupAddress = request.getParameter("pickupAddress");
        b.setPickupAddress(pickupAddress != null && !pickupAddress.isBlank() ? pickupAddress.trim() : recipient.getAddress());
        b.setPickupLat(recipient.getLat());
        b.setPickupLng(recipient.getLng());
        b.setTotalAmount(service.getBasePrice());
        String paymentMethod = request.getParameter("paymentMethod");
        if (!"PAY_NOW".equals(paymentMethod) && !"PAY_LATER".equals(paymentMethod)) {
            paymentMethod = "PAY_LATER";
        }
        b.setPaymentMethod(paymentMethod);

        int bookingId = bookingDAO.createBooking(b);
        b.setBookingId(bookingId);

        if ("PAY_LATER".equals(paymentMethod)) {
            bookingDAO.confirmPayLater(bookingId);
            Booking confirmedBooking = bookingDAO.getBookingById(bookingId);
            request.setAttribute("booking", confirmedBooking);
            request.setAttribute("service", service);
            request.setAttribute("assignedCaregiver", assignedCg);
            request.getRequestDispatcher("/WEB-INF/views/customer/booking-confirm.jsp").forward(request, response);
        } else {
            response.sendRedirect(request.getContextPath() + "/payment/vnpay/create?bookingId=" + bookingId);
        }
    }

    private void handleChangeCaregiver(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        String from = request.getParameter("from");
        Booking b = bookingDAO.getBookingById(bookingId);
        if (b == null || (!"PENDING_PAYMENT".equals(b.getBookingStatus()) && !"CONFIRMED".equals(b.getBookingStatus()))) {
            response.sendRedirect(request.getContextPath() + ("appointments".equals(from) ? "/customer/appointments" : "/customer/booking"));
            return;
        }

        Map<String, Object> newCg = bookingDAO.findRandomAvailableCaregiver(
                b.getServiceId(),
                Timestamp.valueOf(b.getStartTime()),
                Timestamp.valueOf(b.getEndTime()),
                bookingId);

        if (newCg == null) {
            if ("appointments".equals(from)) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments?noOtherCaregiver=1");
                return;
            }
            request.setAttribute("error", "Không còn Caregiver phù hợp khác trong khung giờ này.");
        } else {
            int newCgId = (Integer) newCg.get("caregiverId");
            if (b.getCaregiverId() != null) {
                bookingDAO.excludeAndAssignNewCaregiver(bookingId, b.getCaregiverId(), newCgId);
            }
            b.setCaregiverId(newCgId);
            if ("appointments".equals(from)) {
                response.sendRedirect(request.getContextPath() + "/customer/appointments?caregiverChanged=1");
                return;
            }
            request.setAttribute("assignedCaregiver", newCg);
        }

        request.setAttribute("booking", b);
        request.setAttribute("service", serviceDAO.getServiceById(b.getServiceId()));
        request.getRequestDispatcher("/WEB-INF/views/customer/booking-confirm.jsp").forward(request, response);
    }

    private void handleCancelBooking(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        String from = request.getParameter("from");
        String reason = request.getParameter("reason");
        boolean cancelled = bookingDAO.cancelBooking(bookingId, reason != null ? reason : "Customer cancelled");
        String target = "appointments".equals(from) ? "/customer/appointments" : "/customer/booking";
        response.sendRedirect(request.getContextPath() + target + "?cancelled=" + (cancelled ? "1" : "0"));
    }

    private void handleConfirmCaregiver(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        Booking b = bookingDAO.getBookingById(bookingId);
        request.setAttribute("booking", b);
        request.setAttribute("service", serviceDAO.getServiceById(b.getServiceId()));
        request.getRequestDispatcher("/WEB-INF/views/customer/booking-payment.jsp").forward(request, response);
    }

    private void handleChoosePayment(HttpServletRequest request, HttpServletResponse response)
            throws SQLException, ServletException, IOException {
        int bookingId = Integer.parseInt(request.getParameter("bookingId"));
        String method = request.getParameter("paymentMethod");

        if ("PAY_LATER".equals(method)) {
            bookingDAO.confirmPayLater(bookingId);
            Booking b = bookingDAO.getBookingById(bookingId);
            request.setAttribute("booking", b);
            request.setAttribute("service", serviceDAO.getServiceById(b.getServiceId()));
            request.getRequestDispatcher("/WEB-INF/views/customer/booking-detail.jsp").forward(request, response);
        } else {
            response.sendRedirect(request.getContextPath() + "/payment/vnpay/create?bookingId=" + bookingId);
        }
    }
}
