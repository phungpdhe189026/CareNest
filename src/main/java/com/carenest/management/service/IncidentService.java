package com.carenest.management.service;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.management.dao.ShiftIncidentTicketDAO;
import com.carenest.management.dao.ShiftIncidentTicketDAO.SubmitOutcome;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Staff Payment Incidents &amp; Customer EVV/Shift Incident Tickets (/staff/incidents, /customer/report-incident).
 */
public class IncidentService {

    public static final int MIN_OTHER_INCIDENT_DETAIL_LENGTH = 5;

    private final BookingDAO bookingDAO = new BookingDAO();
    private final ShiftIncidentTicketDAO ticketDAO = new ShiftIncidentTicketDAO();

    public List<Map<String, Object>> getCancelledPaidIncidents() throws SQLException {
        return bookingDAO.getCancelledPaidBookings();
    }

    public boolean resolveIncident(int bookingId) throws SQLException {
        return bookingId > 0 && bookingDAO.markIncidentResolved(bookingId);
    }

    public List<Map<String, Object>> listShiftIncidentTickets() throws SQLException {
        return ticketDAO.listShiftIncidentTickets();
    }

    public boolean resolveShiftIncidentTicket(int ticketId, int staffId, String reply) throws SQLException {
        return ticketId > 0 && staffId > 0 && ticketDAO.resolveTicket(ticketId, staffId, reply);
    }

    public boolean resolveShiftIncidentTicketWithPenalty(
            int ticketId,
            int staffId,
            String reply,
            boolean recordViolation,
            String rawViolationType,
            String rawActionTaken,
            String rawSuspendDays,
            String violationReason) throws SQLException {
        if (ticketId <= 0 || staffId <= 0) {
            return false;
        }
        String violationType = "CUSTOMER_COMPLAINT";
        if (rawViolationType != null) {
            switch (rawViolationType.trim().toUpperCase()) {
                case "NO_SHOW", "FAKE_EVV", "LATE_CANCEL", "CUSTOMER_COMPLAINT" ->
                    violationType = rawViolationType.trim().toUpperCase();
                default -> { }
            }
        }
        String actionTaken = "WARNING";
        if (rawActionTaken != null) {
            switch (rawActionTaken.trim().toUpperCase()) {
                case "WARNING", "TEMP_SUSPEND", "PERMANENT_BLOCK" ->
                    actionTaken = rawActionTaken.trim().toUpperCase();
                default -> { }
            }
        }
        Integer suspendDays = null;
        if (rawSuspendDays != null && !rawSuspendDays.isBlank()) {
            try {
                int parsed = Integer.parseInt(rawSuspendDays.trim());
                if (parsed > 0) suspendDays = parsed;
            } catch (NumberFormatException ignored) { }
        }
        return ticketDAO.resolveTicketWithOptionalPenalty(
                ticketId, staffId, reply, recordViolation, violationType, actionTaken, suspendDays, violationReason);
    }

    public int countPendingStaffIncidents() throws SQLException {
        return ticketDAO.countPendingStaffIncidents();
    }

    /**
     * Validates incident report inputs and records a customer EVV/shift ticket via {@link ShiftIncidentTicketDAO}.
     */
    public CustomerIncidentResult submitCustomerIncident(Integer bookingId, int customerUserId,
                                                       String category, String details) throws SQLException {
        if (bookingId == null || bookingId <= 0 || customerUserId <= 0) {
            return new CustomerIncidentResult(false, "invalid");
        }
        String cleanDetails = details != null ? details.trim() : "";

        String ticketType;
        String baseSummary;
        if ("NOT_ARRIVED_CHECKIN".equals(category)) {
            ticketType = "EVV_MISMATCH";
            baseSummary = "Điều dưỡng báo đã đến nhưng thực tế chưa thấy tới nơi";
        } else if ("NOT_ARRIVED_CHECKOUT".equals(category)) {
            ticketType = "EVV_MISMATCH";
            baseSummary = "Điều dưỡng báo đã xong ca nhưng chưa tới / chưa làm xong";
        } else if ("OTHER".equals(category)) {
            ticketType = "SHIFT_INCIDENT";
            baseSummary = "Sự cố dịch vụ trong ca chăm sóc";
        } else {
            return new CustomerIncidentResult(false, "invalid");
        }

        if ("OTHER".equals(category) && cleanDetails.length() < MIN_OTHER_INCIDENT_DETAIL_LENGTH) {
            return new CustomerIncidentResult(false, "missing_details");
        }

        String description = cleanDetails.isEmpty() ? baseSummary : (baseSummary + " — " + cleanDetails);
        SubmitOutcome outcome = ticketDAO.submitCustomerIncident(bookingId, customerUserId, ticketType, description);
        return switch (outcome) {
            case CREATED -> new CustomerIncidentResult(true, null);
            case ALREADY_OPEN -> new CustomerIncidentResult(false, "already_open");
            case NOT_ELIGIBLE -> new CustomerIncidentResult(false, "not_eligible");
        };
    }

    public record CustomerIncidentResult(boolean created, String errorCode) {
    }
}
