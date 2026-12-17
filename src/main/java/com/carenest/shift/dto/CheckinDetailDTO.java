package com.carenest.shift.dto;

import com.carenest.common.entity.Caregiver;
import java.sql.Timestamp;

/**
 * View/service DTO carrying booking, customer, location, and EVV state for {@code /caregiver/checkin}.
 */
public class CheckinDetailDTO {

    private int bookingId;
    private String bookingCode;
    private String bookingMode;
    private String bookingStatus;
    private String serviceName;
    private Timestamp startTime;
    private Timestamp endTime;
    private String pickupAddress;
    private double pickupLat;
    private double pickupLng;
    private String recipientName;
    private String recipientPhone;
    private String customerName;
    private String customerPhone;
    private String evvOtp;
    private String checkinMethod;
    private Timestamp checkinTime;
    private Double checkinLat;
    private Double checkinLng;
    private String earlyCheckinReason;
    private String contractType;

    private int evvRadiusMeters;
    private int leadWindowMinutes;
    private boolean busyWithOtherShift;
    private boolean tooEarlyToCheckin;
    private long earlyMinutes;
    private boolean crossDayEarlyCheckin;
    private boolean earlyScheduleConflict;
    private int bufferBetweenShiftsMinutes;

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

    public String getEvvOtp() {
        return evvOtp;
    }

    public void setEvvOtp(String evvOtp) {
        this.evvOtp = evvOtp;
    }

    public String getCheckinMethod() {
        return checkinMethod;
    }

    public void setCheckinMethod(String checkinMethod) {
        this.checkinMethod = checkinMethod;
    }

    public Timestamp getCheckinTime() {
        return checkinTime;
    }

    public void setCheckinTime(Timestamp checkinTime) {
        this.checkinTime = checkinTime;
    }

    public Double getCheckinLat() {
        return checkinLat;
    }

    public void setCheckinLat(Double checkinLat) {
        this.checkinLat = checkinLat;
    }

    public Double getCheckinLng() {
        return checkinLng;
    }

    public void setCheckinLng(Double checkinLng) {
        this.checkinLng = checkinLng;
    }

    public String getEarlyCheckinReason() {
        return earlyCheckinReason;
    }

    public void setEarlyCheckinReason(String earlyCheckinReason) {
        this.earlyCheckinReason = earlyCheckinReason;
    }

    public int getEvvRadiusMeters() {
        return evvRadiusMeters;
    }

    public void setEvvRadiusMeters(int evvRadiusMeters) {
        this.evvRadiusMeters = evvRadiusMeters;
    }

    public int getLeadWindowMinutes() {
        return leadWindowMinutes;
    }

    public void setLeadWindowMinutes(int leadWindowMinutes) {
        this.leadWindowMinutes = leadWindowMinutes;
    }

    public boolean isBusyWithOtherShift() {
        return busyWithOtherShift;
    }

    public void setBusyWithOtherShift(boolean busyWithOtherShift) {
        this.busyWithOtherShift = busyWithOtherShift;
    }

    public boolean isTooEarlyToCheckin() {
        return tooEarlyToCheckin;
    }

    public boolean isEarlyCheckin() {
        return tooEarlyToCheckin;
    }

    public void setTooEarlyToCheckin(boolean tooEarlyToCheckin) {
        this.tooEarlyToCheckin = tooEarlyToCheckin;
    }

    public long getEarlyMinutes() {
        return earlyMinutes;
    }

    public void setEarlyMinutes(long earlyMinutes) {
        this.earlyMinutes = earlyMinutes;
    }

    public boolean isCrossDayEarlyCheckin() {
        return crossDayEarlyCheckin;
    }

    public void setCrossDayEarlyCheckin(boolean crossDayEarlyCheckin) {
        this.crossDayEarlyCheckin = crossDayEarlyCheckin;
    }

    public boolean isEarlyScheduleConflict() {
        return earlyScheduleConflict;
    }

    public void setEarlyScheduleConflict(boolean earlyScheduleConflict) {
        this.earlyScheduleConflict = earlyScheduleConflict;
    }

    public int getBufferBetweenShiftsMinutes() {
        return bufferBetweenShiftsMinutes;
    }

    public void setBufferBetweenShiftsMinutes(int bufferBetweenShiftsMinutes) {
        this.bufferBetweenShiftsMinutes = bufferBetweenShiftsMinutes;
    }

    public boolean isPendingOverride() {
        return "CHECKIN_PENDING_OVERRIDE".equals(bookingStatus);
    }

    public boolean isActivePreCheckinStatus() {
        return "CONFIRMED".equals(bookingStatus) || "CHECKIN_PENDING_OVERRIDE".equals(bookingStatus);
    }

    public boolean isCheckedInAlready() {
        return "IN_PROGRESS".equals(bookingStatus)
                || "WAIT_REPORT".equals(bookingStatus)
                || "PENDING_FINAL_PAYMENT".equals(bookingStatus)
                || "READY_TO_CHECKOUT".equals(bookingStatus)
                || "COMPLETED".equals(bookingStatus);
    }

    public boolean isGpsCheckinReady() {
        return isActivePreCheckinStatus()
                && !busyWithOtherShift
                && !earlyScheduleConflict;
    }

    public boolean isCustomerVerifiedCheckinReady() {
        return isGpsCheckinReady();
    }

    public boolean isCheckinWindowReady() {
        return isGpsCheckinReady();
    }

    public String getContractType() {
        return contractType;
    }

    public void setContractType(String contractType) {
        this.contractType = contractType;
    }

    public boolean isLaborContract() {
        return Caregiver.isLaborContract(contractType);
    }

    public boolean isCanViewHealthProfile() {
        return isLaborContract() && ("CONFIRMED".equals(bookingStatus)
                || "PENDING_PAYMENT".equals(bookingStatus)
                || "CHECKIN_PENDING_OVERRIDE".equals(bookingStatus)
                || "IN_PROGRESS".equals(bookingStatus));
    }
}
