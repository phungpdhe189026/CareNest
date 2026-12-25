package com.carenest.auth.dto;

import com.carenest.common.entity.User;
import java.io.Serializable;

/**
 * Safe session representation of an authenticated user (excludes passwordHash and otpCode).
 */
public class UserSessionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int userId;
    private String phone;
    private String email;
    private String fullName;
    private String role;
    private boolean easyMode;
    private boolean payLaterLocked;

    public UserSessionDTO() {
    }

    public static boolean supportsHeaderEasyMode(String role) {
        return "ELDERLY".equals(role) || "FAMILY".equals(role);
    }

    public static boolean supportsProfileEasyMode(String role) {
        return "ELDERLY".equals(role) || "FAMILY".equals(role) || "CAREGIVER".equals(role);
    }

    public static UserSessionDTO fromEntity(User user) {
        UserSessionDTO dto = new UserSessionDTO();
        dto.setUserId(user.getUserId());
        dto.setPhone(user.getPhone());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setRole(user.getRole());
        dto.setEasyMode(supportsProfileEasyMode(user.getRole()) && user.isEasyMode());
        dto.setPayLaterLocked(user.isPayLaterLocked());
        return dto;
    }

    /**
     * Returns the default dashboard path (relative to contextPath) for the user's role.
     */
    public String getDashboardPath() {
        if (role == null) {
            return "/home";
        }
        return switch (role) {
            case "ELDERLY" -> "/elderly/dashboard";
            case "FAMILY" -> "/family/dashboard";
            case "CAREGIVER" -> "/caregiver/dashboard";
            case "STAFF" -> "/staff/dashboard";
            case "MANAGER" -> "/manager/dashboard";
            case "ADMIN" -> "/admin/accounts";
            default -> "/home";
        };
    }

    public String getRoleDisplayName() {
        if (role == null) {
            return "";
        }
        return switch (role) {
            case "ELDERLY" -> "Người cao tuổi";
            case "FAMILY" -> "Người thân (Customer)";
            case "CAREGIVER" -> "Điều dưỡng (Caregiver)";
            case "STAFF" -> "Nhân viên CSKH (Staff)";
            case "MANAGER" -> "Quản lý vận hành (Manager)";
            case "ADMIN" -> "Quản trị hệ thống (Admin)";
            default -> role;
        };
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

    public boolean isEasyModeOnHeader() {
        return supportsHeaderEasyMode(role);
    }

    public boolean isEasyModeAllowed() {
        return supportsProfileEasyMode(role);
    }

    public boolean isEasyMode() {
        return easyMode;
    }

    public void setEasyMode(boolean easyMode) {
        this.easyMode = easyMode;
    }

    public boolean isPayLaterLocked() {
        return payLaterLocked;
    }

    public void setPayLaterLocked(boolean payLaterLocked) {
        this.payLaterLocked = payLaterLocked;
    }
}
