package com.carenest.booking.service;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.CareRecipient;
import com.carenest.common.entity.Service;
import com.carenest.management.dao.ServiceDAO;
import com.carenest.shift.service.CheckinService;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer for Customer Booking and Appointments.
 */
public class BookingService {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();
    private final CheckinService checkinService = new CheckinService();

    public Map<String, Object> loadBookingFormData(UserSessionDTO user) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("categories", serviceDAO.getDistinctActiveCategories());
        data.put("services", serviceDAO.getAllActiveServices());
        if ("FAMILY".equalsIgnoreCase(user.getRole())) {
            List<CareRecipient> recipients = bookingDAO.getRecipientsByGuardian(user.getUserId());
            data.put("recipients", recipients);
        } else {
            CareRecipient selfRecipient = bookingDAO.getRecipientByElderlyUser(user.getUserId());
            data.put("selfRecipient", selfRecipient);
        }
        return data;
    }

    public List<Map<String, Object>> loadCustomerAppointments(int userId) throws SQLException {
        bookingDAO.processPlatformDispatchTick();
        checkinService.ensureEvvOtpsForCustomer(userId);
        return bookingDAO.getBookingsByUser(userId);
    }

    public Service getActiveServiceById(int serviceId) throws SQLException {
        Service service = serviceDAO.getServiceById(serviceId);
        return (service != null && service.isActive()) ? service : null;
    }
}
