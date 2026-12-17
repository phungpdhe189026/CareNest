package com.carenest.shift.service;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.entity.Caregiver;
import com.carenest.common.entity.PostShiftReport;
import com.carenest.common.util.GeoUtil;
import com.carenest.shift.dao.ShiftDAO;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Service layer for Caregiver shifts dashboard, availability/GPS, marketplace claim/cancel,
 * and post-shift report submission ({@code /caregiver/shifts}, {@code /caregiver/shift}).
 */
public class CaregiverShiftService {

    private static final int MIN_SYSTOLIC = 40;
    private static final int MAX_SYSTOLIC = 300;
    private static final int MIN_DIASTOLIC = 20;
    private static final int MAX_DIASTOLIC = 200;
    private static final int MIN_HEART_RATE = 20;
    private static final int MAX_HEART_RATE = 250;
    private static final BigDecimal MIN_TEMP = new BigDecimal("30.0");
    private static final BigDecimal MAX_TEMP = new BigDecimal("45.0");
    private static final int MAX_MINOR_INCIDENTS_LEN = 500;
    private static final int MAX_HEALTH_SUMMARY_LEN = 1000;

    private final ShiftDAO shiftDAO;
    private final BookingDAO bookingDAO;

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
     * Validates clinical vital-sign ranges and summary lengths before saving {@code PostShiftReports}.
     */
    public ReportSubmitResult submitPostShiftReport(int bookingId, int caregiverId,
                                                    String rawSystolicBp, String rawDiastolicBp,
                                                    String rawHeartRate, String rawTemperature,
                                                    String minorIncidents, String healthSummary,
                                                    boolean hasAbnormalTrend) throws SQLException {
        if (bookingId <= 0) {
            return ReportSubmitResult.error("Mã ca làm việc không hợp lệ.");
        }

        Integer systolic = parseOptionalIntInRange(rawSystolicBp, MIN_SYSTOLIC, MAX_SYSTOLIC);
        if (isNonBlank(rawSystolicBp) && systolic == null) {
            return ReportSubmitResult.error("Huyết áp tâm thu phải từ " + MIN_SYSTOLIC + " đến " + MAX_SYSTOLIC + " mmHg.");
        }
        Integer diastolic = parseOptionalIntInRange(rawDiastolicBp, MIN_DIASTOLIC, MAX_DIASTOLIC);
        if (isNonBlank(rawDiastolicBp) && diastolic == null) {
            return ReportSubmitResult.error("Huyết áp tâm trương phải từ " + MIN_DIASTOLIC + " đến " + MAX_DIASTOLIC + " mmHg.");
        }
        if (systolic != null && diastolic != null && systolic <= diastolic) {
            return ReportSubmitResult.error("Huyết áp tâm thu phải lớn hơn huyết áp tâm trương.");
        }

        Integer heartRate = parseOptionalIntInRange(rawHeartRate, MIN_HEART_RATE, MAX_HEART_RATE);
        if (isNonBlank(rawHeartRate) && heartRate == null) {
            return ReportSubmitResult.error("Nhịp tim phải nằm trong khoảng " + MIN_HEART_RATE + "–" + MAX_HEART_RATE + " bpm.");
        }

        BigDecimal temperature = parseOptionalDecimalInRange(rawTemperature, MIN_TEMP, MAX_TEMP);
        if (isNonBlank(rawTemperature) && temperature == null) {
            return ReportSubmitResult.error("Nhiệt độ cơ thể phải nằm trong khoảng 30.0–45.0 °C.");
        }

        String cleanSummary = healthSummary != null ? healthSummary.trim() : "";
        if (cleanSummary.isEmpty()) {
            return ReportSubmitResult.error("Vui lòng nhập tóm tắt tình trạng sức khỏe & công việc đã thực hiện.");
        }
        if (cleanSummary.length() > MAX_HEALTH_SUMMARY_LEN) {
            cleanSummary = cleanSummary.substring(0, MAX_HEALTH_SUMMARY_LEN);
        }

        String cleanMinor = minorIncidents != null ? minorIncidents.trim() : "";
        if (cleanMinor.length() > MAX_MINOR_INCIDENTS_LEN) {
            cleanMinor = cleanMinor.substring(0, MAX_MINOR_INCIDENTS_LEN);
        }

        PostShiftReport report = new PostShiftReport();
        report.setBookingId(bookingId);
        report.setCaregiverId(caregiverId);
        report.setSystolicBp(systolic);
        report.setDiastolicBp(diastolic);
        report.setHeartRate(heartRate);
        report.setTemperature(temperature);
        report.setMinorIncidents(cleanMinor.isEmpty() ? null : cleanMinor);
        report.setHealthSummary(cleanSummary);
        report.setAbnormalTrend(hasAbnormalTrend);

        String nextStatus = shiftDAO.submitPostShiftReport(report);
        if (nextStatus == null) {
            return ReportSubmitResult.error("Trạng thái ca hiện tại không cho phép nộp Báo cáo sau ca.");
        }
        return ReportSubmitResult.success(nextStatus);
    }

    private static boolean isNonBlank(String raw) {
        return raw != null && !raw.isBlank();
    }

    private static Integer parseOptionalIntInRange(String raw, int min, int max) {
        if (!isNonBlank(raw)) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return (val >= min && val <= max) ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static BigDecimal parseOptionalDecimalInRange(String raw, BigDecimal min, BigDecimal max) {
        if (!isNonBlank(raw)) {
            return null;
        }
        try {
            BigDecimal val = new BigDecimal(raw.trim());
            return (val.compareTo(min) >= 0 && val.compareTo(max) <= 0) ? val : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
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
