package com.carenest.shift.dto;

import com.carenest.common.util.ShiftTimeUtil;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * View/service DTO carrying booking, post-shift report, payment, and EVV check-out state for {@code /caregiver/checkout}.
 */
public class CheckoutDetailDTO {

    private int bookingId;
    private String bookingCode;
    private String bookingMode;
    private String bookingStatus;
    private String paymentMethod;
    private String paymentStatus;
    private String serviceName;
    private Timestamp startTime;
    private Timestamp endTime;
    private Timestamp checkinTime;
    private String checkinMethod;
    private String earlyCheckinReason;
    private Timestamp checkoutTime;
    private String pickupAddress;
    private double pickupLat;
    private double pickupLng;
    private String recipientName;
    private String recipientPhone;
    private String customerName;
    private String customerPhone;
    private BigDecimal totalAmount;
    private BigDecimal estimatedPayout;
    private int commissionPct;
    private boolean hasReport;
    private String reportSummary;
    private String reportIncidents;
    private boolean reportAbnormalTrend;
    private Timestamp reportSubmittedAt;
    private String evvOtp;
    private int evvRadiusMeters;
    private int minShiftMinutes;

    public int getBookingId() {
        return bookingId;
    }

    public void setBookingId(int bookingId) {
        this.bookingId = bookingId;
    }

    public String getBookingCode() {
        return bookingCode;
    }

    public void setBookingCode(String bookingCode) {
        this.bookingCode = bookingCode;
    }

    public String getBookingMode() {
        return bookingMode;
    }

    public void setBookingMode(String bookingMode) {
        this.bookingMode = bookingMode;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public Timestamp getStartTime() {
        return startTime;
    }

    public void setStartTime(Timestamp startTime) {
        this.startTime = startTime;
    }

    public Timestamp getEndTime() {
        return endTime;
    }

    public void setEndTime(Timestamp endTime) {
        this.endTime = endTime;
    }

    public Timestamp getCheckinTime() {
        return checkinTime;
    }

    public void setCheckinTime(Timestamp checkinTime) {
        this.checkinTime = checkinTime;
    }

    public String getCheckinMethod() {
        return checkinMethod;
    }

    public void setCheckinMethod(String checkinMethod) {
        this.checkinMethod = checkinMethod;
    }

    public String getEarlyCheckinReason() {
        return earlyCheckinReason;
    }

    public void setEarlyCheckinReason(String earlyCheckinReason) {
        this.earlyCheckinReason = earlyCheckinReason;
    }

    public Timestamp getCheckoutTime() {
        return checkoutTime;
    }

    public void setCheckoutTime(Timestamp checkoutTime) {
        this.checkoutTime = checkoutTime;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public void setPickupAddress(String pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public double getPickupLat() {
        return pickupLat;
    }

    public void setPickupLat(double pickupLat) {
        this.pickupLat = pickupLat;
    }

    public double getPickupLng() {
        return pickupLng;
    }

    public void setPickupLng(double pickupLng) {
        this.pickupLng = pickupLng;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getRecipientPhone() {
        return recipientPhone;
    }

    public void setRecipientPhone(String recipientPhone) {
        this.recipientPhone = recipientPhone;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getEstimatedPayout() {
        return estimatedPayout;
    }

    public void setEstimatedPayout(BigDecimal estimatedPayout) {
        this.estimatedPayout = estimatedPayout;
    }

    public int getCommissionPct() {
        return commissionPct;
    }

    public void setCommissionPct(int commissionPct) {
        this.commissionPct = commissionPct;
    }

    public boolean isHasReport() {
        return hasReport;
    }

    public void setHasReport(boolean hasReport) {
        this.hasReport = hasReport;
    }

    public String getReportSummary() {
        return reportSummary;
    }

    public void setReportSummary(String reportSummary) {
        this.reportSummary = reportSummary;
    }

    public String getReportIncidents() {
        return reportIncidents;
    }

    public void setReportIncidents(String reportIncidents) {
        this.reportIncidents = reportIncidents;
    }

    public boolean isReportAbnormalTrend() {
        return reportAbnormalTrend;
    }

    public void setReportAbnormalTrend(boolean reportAbnormalTrend) {
        this.reportAbnormalTrend = reportAbnormalTrend;
    }

    public Timestamp getReportSubmittedAt() {
        return reportSubmittedAt;
    }

    public void setReportSubmittedAt(Timestamp reportSubmittedAt) {
        this.reportSubmittedAt = reportSubmittedAt;
    }

    public String getEvvOtp() {
        return evvOtp;
    }

    public void setEvvOtp(String evvOtp) {
        this.evvOtp = evvOtp;
    }

    public int getEvvRadiusMeters() {
        return evvRadiusMeters;
    }

    public void setEvvRadiusMeters(int evvRadiusMeters) {
        this.evvRadiusMeters = evvRadiusMeters;
    }

    public int getMinShiftMinutes() {
        return minShiftMinutes;
    }

    public void setMinShiftMinutes(int minShiftMinutes) {
        this.minShiftMinutes = minShiftMinutes;
    }

    public String getCheckinMethodDisplay() {
        return ShiftTimeUtil.formatCheckinMethod(checkinMethod);
    }

    public long getElapsedMinutes() {
        if (checkinTime == null) {
            return -1L;
        }
        return Math.max(0L, Duration.between(checkinTime.toLocalDateTime(), LocalDateTime.now()).toMinutes());
    }

    public String getElapsedDurationDisplay() {
        if (checkinTime == null) {
            return "Chưa ghi nhận giờ Check-in";
        }
        return ShiftTimeUtil.formatDuration(checkinTime, Timestamp.valueOf(LocalDateTime.now()));
    }

    public boolean isCompletedAlready() {
        return "COMPLETED".equals(bookingStatus);
    }

    public boolean isReadyStatus() {
        return "READY_TO_CHECKOUT".equals(bookingStatus) || "WAIT_REPORT".equals(bookingStatus);
    }

    public boolean isPaid() {
        return "PAID".equals(paymentStatus);
    }

    public boolean isReadyToCheckout() {
        return isReadyStatus() && isPaid() && hasReport;
    }

    public boolean isTooEarlyToCheckout() {
        return false;
    }

    public boolean isGpsCheckoutReady() {
        return isReadyToCheckout();
    }

    public boolean isOtpCheckoutReady() {
        return isReadyToCheckout();
    }
}
