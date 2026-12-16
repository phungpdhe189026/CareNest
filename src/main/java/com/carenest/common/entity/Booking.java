package com.carenest.common.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity mapped to table {@code Bookings}.
 */
public class Booking implements Serializable {

    private static final long serialVersionUID = 1L;

    private int bookingId;
    private String bookingCode;
    private String bookingMode;
    private int creatorUserId;
    private int payerUserId;
    private int recipientId;
    private int serviceId;
    private Integer caregiverId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime searchExpiresAt;
    private LocalDateTime acceptedAt;
    private String pickupAddress;
    private double pickupLat;
    private double pickupLng;
    private String dropoffAddress;
    private Double dropoffLat;
    private Double dropoffLng;
    private BigDecimal totalAmount;
    private BigDecimal gatewayPaid;
    private BigDecimal caregiverPayout;
    private String paymentMethod;
    private String paymentStatus;
    private LocalDateTime paymentDeadlineAt;
    private String bookingStatus;
    private String evvOtp;
    private String checkinMethod;
    private LocalDateTime checkinTime;
    private Double checkinLat;
    private Double checkinLng;
    private LocalDateTime checkoutTime;
    private Double checkoutLat;
    private Double checkoutLng;
    /** Maps to column {@code is_late_cancel}. */
    private boolean lateCancel;
    private String cancelReason;
    private LocalDateTime cancelledAt;
    private LocalDateTime createdAt;

    public Booking() {
    }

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

    public int getCreatorUserId() {
        return creatorUserId;
    }

    public void setCreatorUserId(int creatorUserId) {
        this.creatorUserId = creatorUserId;
    }

    public int getPayerUserId() {
        return payerUserId;
    }

    public void setPayerUserId(int payerUserId) {
        this.payerUserId = payerUserId;
    }

    public int getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(int recipientId) {
        this.recipientId = recipientId;
    }

    public int getServiceId() {
        return serviceId;
    }

    public void setServiceId(int serviceId) {
        this.serviceId = serviceId;
    }

    public Integer getCaregiverId() {
        return caregiverId;
    }

    public void setCaregiverId(Integer caregiverId) {
        this.caregiverId = caregiverId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public LocalDateTime getSearchExpiresAt() {
        return searchExpiresAt;
    }

    public void setSearchExpiresAt(LocalDateTime searchExpiresAt) {
        this.searchExpiresAt = searchExpiresAt;
    }

    public LocalDateTime getAcceptedAt() {
        return acceptedAt;
    }

    public void setAcceptedAt(LocalDateTime acceptedAt) {
        this.acceptedAt = acceptedAt;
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

    public String getDropoffAddress() {
        return dropoffAddress;
    }

    public void setDropoffAddress(String dropoffAddress) {
        this.dropoffAddress = dropoffAddress;
    }

    public Double getDropoffLat() {
        return dropoffLat;
    }

    public void setDropoffLat(Double dropoffLat) {
        this.dropoffLat = dropoffLat;
    }

    public Double getDropoffLng() {
        return dropoffLng;
    }

    public void setDropoffLng(Double dropoffLng) {
        this.dropoffLng = dropoffLng;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getGatewayPaid() {
        return gatewayPaid;
    }

    public void setGatewayPaid(BigDecimal gatewayPaid) {
        this.gatewayPaid = gatewayPaid;
    }

    public BigDecimal getCaregiverPayout() {
        return caregiverPayout;
    }

    public void setCaregiverPayout(BigDecimal caregiverPayout) {
        this.caregiverPayout = caregiverPayout;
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

    public LocalDateTime getPaymentDeadlineAt() {
        return paymentDeadlineAt;
    }

    public void setPaymentDeadlineAt(LocalDateTime paymentDeadlineAt) {
        this.paymentDeadlineAt = paymentDeadlineAt;
    }

    public String getBookingStatus() {
        return bookingStatus;
    }

    public boolean isCreatorOrPayer(int userId) {
        return creatorUserId == userId || payerUserId == userId;
    }

    public boolean isPayLaterStage() {
        return switch (bookingStatus) {
            case "IN_PROGRESS", "WAIT_REPORT", "PENDING_FINAL_PAYMENT", "READY_TO_CHECKOUT" -> true;
            default -> false;
        };
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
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

    public LocalDateTime getCheckinTime() {
        return checkinTime;
    }

    public void setCheckinTime(LocalDateTime checkinTime) {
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

    public LocalDateTime getCheckoutTime() {
        return checkoutTime;
    }

    public void setCheckoutTime(LocalDateTime checkoutTime) {
        this.checkoutTime = checkoutTime;
    }

    public Double getCheckoutLat() {
        return checkoutLat;
    }

    public void setCheckoutLat(Double checkoutLat) {
        this.checkoutLat = checkoutLat;
    }

    public Double getCheckoutLng() {
        return checkoutLng;
    }

    public void setCheckoutLng(Double checkoutLng) {
        this.checkoutLng = checkoutLng;
    }

    public boolean isLateCancel() {
        return lateCancel;
    }

    public void setLateCancel(boolean lateCancel) {
        this.lateCancel = lateCancel;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
