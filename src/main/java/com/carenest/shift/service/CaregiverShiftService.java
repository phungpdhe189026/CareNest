package com.carenest.shift.service;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Caregiver;
import com.carenest.shift.dao.ShiftDAO;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Service layer for Caregiver Shifts and Pre-booked Minitab (/caregiver/shifts).
 */
public class CaregiverShiftService {

    private final ShiftDAO shiftDAO = new ShiftDAO();
    private final BookingDAO bookingDAO = new BookingDAO();

    public Map<String, Object> loadDashboardData(int caregiverId) throws SQLException {
        bookingDAO.processPlatformDispatchTick();
        Map<String, Object> data = new HashMap<>();
        String contractType = shiftDAO.getCaregiverContractType(caregiverId);
        data.put("contractType", contractType);
        data.put("canViewHealthProfile", Caregiver.isLaborContract(contractType));
        data.put("isOnline", shiftDAO.isCaregiverOnline(caregiverId));
        data.put("caregiverLoc", shiftDAO.getCaregiverLocationInfo(caregiverId));
        data.put("isBusyWithShift", shiftDAO.isCaregiverBusyWithShift(caregiverId));
        data.put("openInstantJobs", shiftDAO.getOpenInstantBookingsForCaregiver(caregiverId));
        data.put("openScheduledJobs", shiftDAO.getOpenScheduledBookingsForCaregiver(caregiverId));
        data.put("shifts", shiftDAO.getShiftsByCaregiverId(caregiverId));
        data.put("nowMillis", System.currentTimeMillis());
        return data;
    }
}
