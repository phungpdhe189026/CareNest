package com.carenest.management.service;

import com.carenest.booking.dao.BookingDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Staff Payment Incidents (/staff/incidents).
 */
public class IncidentService {

    private final BookingDAO bookingDAO = new BookingDAO();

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
}
