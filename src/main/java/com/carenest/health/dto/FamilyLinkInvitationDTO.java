package com.carenest.health.dto;

import java.time.LocalDateTime;

/** Thong tin loi moi ket noi gia dinh hien thi tren giao dien UC-03. */
public class FamilyLinkInvitationDTO {
    private int invitationId;
    private String familyName;
    private String familyPhone;
    private String familyEmail;
    private String elderlyName;
    private String elderlyPhone;
    private String status;
    private LocalDateTime createdAt;

    public int getInvitationId() { return invitationId; }
    public void setInvitationId(int invitationId) { this.invitationId = invitationId; }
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
