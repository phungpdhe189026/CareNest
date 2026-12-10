package com.carenest.common.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Entity mapped to table {@code Users}.
 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private int userId;
    private String phone;
    private String email;
    private String passwordHash;
    private String fullName;
    private String role;
    private String status;
    private boolean easyMode;
    private int lateCancelCount;
    private boolean payLaterLocked;
    /** Maps to column {@code is_blocked}. */
    private boolean blocked;
    private String otpCode;
    private LocalDateTime otpExpiresAt;
    private LocalDateTime createdAt;

    public User() {
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isEasyMode() {
        return easyMode;
    }

    public void setEasyMode(boolean easyMode) {
        this.easyMode = easyMode;
    }

    public int getLateCancelCount() {
        return lateCancelCount;
    }

    public void setLateCancelCount(int lateCancelCount) {
        this.lateCancelCount = lateCancelCount;
    }

    public boolean isPayLaterLocked() {
        return payLaterLocked;
    }

    public void setPayLaterLocked(boolean payLaterLocked) {
        this.payLaterLocked = payLaterLocked;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public String getOtpCode() {
        return otpCode;
    }

    public void setOtpCode(String otpCode) {
        this.otpCode = otpCode;
    }

    public LocalDateTime getOtpExpiresAt() {
        return otpExpiresAt;
    }

    public void setOtpExpiresAt(LocalDateTime otpExpiresAt) {
        this.otpExpiresAt = otpExpiresAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
