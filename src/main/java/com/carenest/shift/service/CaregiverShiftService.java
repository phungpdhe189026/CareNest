package com.carenest.shift.service;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Caregiver;
import com.carenest.common.entity.PostShiftReport;
import com.carenest.common.util.GeoUtil;
import com.carenest.management.service.CaregiverViolationService;
import com.carenest.shift.dao.ShiftDAO;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Service layer for Caregiver shifts dashboard, availability/GPS, marketplace claim/cancel,
 * and post-shift report submission ({@code /caregiver/shifts}, {@code /caregiver/shift}).
 */
public class CaregiverShiftService {

    private static final int MAX_MINOR_INCIDENTS_LEN = 500;
    private static final int MAX_HEALTH_SUMMARY_LEN = 1000;

    private final ShiftDAO shiftDAO;
    private final BookingDAO bookingDAO;
    private final CaregiverViolationService violationService = new CaregiverViolationService();

    public CaregiverShiftService() {
        this(new ShiftDAO(), new BookingDAO());
    }

    CaregiverShiftService(ShiftDAO shiftDAO, BookingDAO bookingDAO) {
        this.shiftDAO = shiftDAO;
        this.bookingDAO = bookingDAO;
    }

    public Map<String, Object> loadDashboardData(int caregiverId) throws SQLException {
        bookingDAO.processPlatformDispatchTick();
        Map<String, Object> data = new HashMap<>();
        String contractType = shiftDAO.getCaregiverContractType(caregiverId);
        data.put("contractType", contractType);
        data.put("canViewHealthProfile", Caregiver.isLaborContract(contractType));
        data.put("isOnline", shiftDAO.isCaregiverOnline(caregiverId));
        data.put("caregiverLoc", shiftDAO.getCaregiverLocationInfo(caregiverId));
        data.put("isBusyWithShift", shiftDAO.isCaregiverBusyWithShift(caregiverId));
        Map<String, Object> penalty = violationService.getCaregiverPenaltyStatus(caregiverId);
        data.put("isSuspended", Boolean.TRUE.equals(penalty.get("suspended")));
        data.put("suspendedUntilStr", penalty.get("suspendedUntilStr"));
        data.put("violationCount", penalty.get("violationCount"));
        data.put("latestViolationReason", penalty.get("latestViolationReason"));
        data.put("latestViolationTypeLabel", penalty.get("latestViolationTypeLabel"));
        data.put("openInstantJobs", shiftDAO.getOpenInstantBookingsForCaregiver(caregiverId));
        data.put("openScheduledJobs", shiftDAO.getOpenScheduledBookingsForCaregiver(caregiverId));
        data.put("shifts", shiftDAO.getShiftsByCaregiverId(caregiverId));
        data.put("nowMillis", System.currentTimeMillis());
        return data;
    }

    public boolean setCaregiverOnline(int caregiverId, boolean online, Double lat, Double lng) throws SQLException {
        return shiftDAO.setCaregiverOnline(caregiverId, online, lat, lng);
    }

    public boolean updateCaregiverLocation(int caregiverId, Double lat, Double lng) throws SQLException {
        return GeoUtil.isValidCoordinates(lat, lng) && shiftDAO.updateCaregiverLocation(caregiverId, lat, lng);
    }

    public String acceptMarketBooking(int bookingId, int caregiverId) throws SQLException {
        if (bookingId <= 0) {
            return "not_found";
        }
        return shiftDAO.acceptMarketBooking(bookingId, caregiverId);
    }

    public boolean cancelShiftByCaregiver(int bookingId, int caregiverId, String reason) throws SQLException {
        if (bookingId <= 0) {
            return false;
        }
        return shiftDAO.cancelShiftByCaregiver(bookingId, caregiverId, reason);
    }

    /**
     * Validates the two narrative fields in the shared post-shift report form.
     */
    public ReportSubmitResult submitPostShiftReport(int bookingId, int caregiverId,
                                                    String minorIncidents, String healthSummary) throws SQLException {
        if (bookingId <= 0) {
            return ReportSubmitResult.error("Mã ca làm việc không hợp lệ.");
        }

        String cleanSummary = healthSummary != null ? healthSummary.trim() : "";
        if (cleanSummary.isEmpty()) {
            return ReportSubmitResult.error("Vui lòng nhập tóm tắt tình trạng sức khỏe & công việc đã thực hiện.");
        }
        if (cleanSummary.length() > MAX_HEALTH_SUMMARY_LEN) {
            return ReportSubmitResult.error("Phần tóm tắt tối đa " + MAX_HEALTH_SUMMARY_LEN + " ký tự.");
        }

        String cleanMinor = minorIncidents != null ? minorIncidents.trim() : "";
        if (cleanMinor.length() > MAX_MINOR_INCIDENTS_LEN) {
            return ReportSubmitResult.error("Sự cố nhỏ tối đa " + MAX_MINOR_INCIDENTS_LEN + " ký tự.");
        }

        PostShiftReport report = new PostShiftReport();
        report.setBookingId(bookingId);
        report.setCaregiverId(caregiverId);
        report.setSystolicBp(null);
        report.setDiastolicBp(null);
        report.setHeartRate(null);
        report.setTemperature(null);
        report.setMinorIncidents(cleanMinor.isEmpty() ? null : cleanMinor);
        report.setHealthSummary(cleanSummary);
        report.setAbnormalTrend(false);

        String nextStatus = shiftDAO.submitPostShiftReport(report);
        if (nextStatus == null) {
            return ReportSubmitResult.error("Trạng thái ca hiện tại không cho phép nộp Báo cáo sau ca.");
        }
        return ReportSubmitResult.success(nextStatus);
    }

    public record ReportSubmitResult(boolean ok, String nextStatus, String errorMessage) {
        static ReportSubmitResult success(String nextStatus) {
            return new ReportSubmitResult(true, nextStatus, null);
        }

        static ReportSubmitResult error(String message) {
            return new ReportSubmitResult(false, null, message);
        }
    }
}
