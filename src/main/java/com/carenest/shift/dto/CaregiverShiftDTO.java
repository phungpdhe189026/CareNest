package com.carenest.shift.dto;

import com.carenest.common.util.ShiftTimeUtil;
import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * Data transfer object representing a shift assigned to a caregiver or open on the platform marketplace.
 */
public class CaregiverShiftDTO {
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
    private Timestamp searchExpiresAt;
    private String pickupAddress;
    private Double pickupLat;
    private Double pickupLng;
    private String recipientName;
    private String recipientGender;
    private Integer recipientAge;
    private String chronicConditions;
    private String healthNotes;
    private BigDecimal totalAmount;
    private BigDecimal caregiverPayout;
    private boolean hasReport;
    private Double distanceKm;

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

    public long getEarlyCheckedInMinutes() {
        return ShiftTimeUtil.computeEarlyMinutes(startTime, checkinTime, ShiftTimeUtil.DEFAULT_EARLY_LEAD_MINUTES);
    }

    public String getActualDurationDisplay() {
        return ShiftTimeUtil.formatDuration(checkinTime, checkoutTime);
    }

    public String getCheckinMethodDisplay() {
        return ShiftTimeUtil.formatCheckinMethod(checkinMethod);
    }

    public Timestamp getSearchExpiresAt() {
        return searchExpiresAt;
    }

    public void setSearchExpiresAt(Timestamp searchExpiresAt) {
        this.searchExpiresAt = searchExpiresAt;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public void setPickupAddress(String pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public Double getPickupLat() {
        return pickupLat;
    }

    public void setPickupLat(Double pickupLat) {
        this.pickupLat = pickupLat;
    }

    public Double getPickupLng() {
        return pickupLng;
    }

    public void setPickupLng(Double pickupLng) {
        this.pickupLng = pickupLng;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getRecipientGender() {
        return recipientGender;
    }

    public void setRecipientGender(String recipientGender) {
        this.recipientGender = recipientGender;
    }

    public Integer getRecipientAge() {
        return recipientAge;
    }

    public void setRecipientAge(Integer recipientAge) {
        this.recipientAge = recipientAge;
    }

    public String getChronicConditions() {
        return chronicConditions;
    }

    public void setChronicConditions(String chronicConditions) {
        this.chronicConditions = chronicConditions;
    }

    public String getHealthNotes() {
        return healthNotes;
    }

    public void setHealthNotes(String healthNotes) {
        this.healthNotes = healthNotes;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getCaregiverPayout() {
        return caregiverPayout;
    }

    public void setCaregiverPayout(BigDecimal caregiverPayout) {
        this.caregiverPayout = caregiverPayout;
    }

    public boolean isHasReport() {
        return hasReport;
    }

    public void setHasReport(boolean hasReport) {
        this.hasReport = hasReport;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(Double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public String getModeDisplay() {
        return "INSTANT".equalsIgnoreCase(bookingMode) ? "Đặt ngay (Khẩn cấp)" : "Đặt trước (Theo lịch)";
    }

    /**
     * Returns Vietnamese honorific + name + age, e.g. "Ông Nguyễn Văn Hùng (76t)".
     */
    public String getRecipientDisplay() {
        String name = recipientName != null ? recipientName.trim() : "Người cao tuổi";
        String lower = name.toLowerCase();
        String prefix = "";
        if (!lower.startsWith("ông ") && !lower.startsWith("bà ")) {
            if ("MALE".equalsIgnoreCase(recipientGender)) {
                prefix = "Ông ";
            } else if ("FEMALE".equalsIgnoreCase(recipientGender)) {
                prefix = "Bà ";
            }
        }
        String agePart = recipientAge != null ? " (" + recipientAge + "t)" : "";
        return prefix + name + agePart;
    }

    public String getBookingStatusDisplay() {
        return ShiftTimeUtil.formatBookingStatus(bookingStatus);
    }

    /**
     * Returns payment label in Vietnamese.
     */
    public String getPaymentDisplay() {
        if ("PAID".equalsIgnoreCase(paymentStatus)) {
            return "Đã thanh toán";
        }
        if ("REFUND_REQUIRED".equalsIgnoreCase(paymentStatus)) {
            return "Chờ hoàn tiền ngoài hệ thống";
        }
        if ("REFUNDED_EXTERNAL".equalsIgnoreCase(paymentStatus)) {
            return "Đã hoàn tiền ngoài hệ thống";
        }
        if ("PAY_LATER".equalsIgnoreCase(paymentMethod)) {
            return "Chưa thanh toán (" + ShiftTimeUtil.formatPaymentMethod(paymentMethod) + ")";
        }
        return "Chưa thanh toán";
    }

    private String cancelReason;

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }
}
