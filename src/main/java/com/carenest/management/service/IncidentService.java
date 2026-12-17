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
        if (bookingId <= 0) {
            return false;
        }
        bookingDAO.markIncidentResolved(bookingId);
        return true;
    }

    public List<Map<String, Object>> listShiftIncidentTickets() throws SQLException {
        return ticketDAO.listShiftIncidentTickets();
    }

    public boolean resolveShiftIncidentTicket(int ticketId, int staffId, String reply) throws SQLException {
        return ticketId > 0 && staffId > 0 && ticketDAO.resolveTicket(ticketId, staffId, reply);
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
            baseSummary = "Điều dưỡng đã ấn Check-in nhưng chưa thấy đến nơi";
        } else if ("NOT_ARRIVED_CHECKOUT".equals(category)) {
            ticketType = "EVV_MISMATCH";
            baseSummary = "Điều dưỡng đã ấn Check-out nhưng không thấy đến / chưa hoàn thành ca";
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
