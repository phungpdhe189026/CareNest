package com.carenest.health.dto;

import java.time.LocalDateTime;

/**
 * DTO hiển thị lời mời/chia sẻ giữa tài khoản FAMILY và ELDERLY.
 * Các thuộc tính được DAO điền từ kết quả truy vấn, sau đó Controller gửi sang JSP.
 */
public class FamilyLinkInvitationDTO {
    // ID lời mời, dùng khi người cao tuổi chấp nhận hoặc từ chối.
    private int invitationId;
    // Tài khoản người thân đã gửi lời mời hoặc đang được cấp quyền.
    private int familyUserId;
    // Tên/liên hệ hai bên; mỗi màn hình dùng các trường tương ứng với vai trò.
    private String familyName;
    private String familyPhone;
    private String familyEmail;
    private String elderlyName;
    private String elderlyPhone;
    private String status;
    private LocalDateTime createdAt;

    public int getInvitationId() { return invitationId; }
    public void setInvitationId(int invitationId) { this.invitationId = invitationId; }
    public int getFamilyUserId() { return familyUserId; }
    public void setFamilyUserId(int familyUserId) { this.familyUserId = familyUserId; }
    public String getFamilyName() { return familyName; }
    public void setFamilyName(String familyName) { this.familyName = familyName; }
    public String getFamilyPhone() { return familyPhone; }
    public void setFamilyPhone(String familyPhone) { this.familyPhone = familyPhone; }
    public String getFamilyEmail() { return familyEmail; }
    public void setFamilyEmail(String familyEmail) { this.familyEmail = familyEmail; }
    public String getElderlyName() { return elderlyName; }
    public void setElderlyName(String elderlyName) { this.elderlyName = elderlyName; }
    public String getElderlyPhone() { return elderlyPhone; }
    public void setElderlyPhone(String elderlyPhone) { this.elderlyPhone = elderlyPhone; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
