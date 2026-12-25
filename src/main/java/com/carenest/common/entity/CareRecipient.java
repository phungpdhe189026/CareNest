package com.carenest.common.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Entity mapped to table {@code CareRecipients}.
 */
public class CareRecipient implements Serializable {

    private static final long serialVersionUID = 1L;

    private int recipientId;
    private Integer elderlyUserId;
    private Integer guardianUserId;
    /** Maps to column {@code is_dependent}. */
    private boolean dependent;
    private String linkStatus;
    private String fullName;
    private LocalDate dob;
    private String gender;
    private String chronicConditions;
    private String allergies;
    private String healthNotes;
    /** JSON-serialized detailed health-examination form stored in CareRecipients. */
    private String medicalExaminationJson;
    /** Optional portrait crop saved inside CareRecipients.profile_photo. */
    private byte[] profilePhoto;
    private String profilePhotoContentType;
    /** Original health examination PDF stored in CareRecipients. */
    private byte[] healthPdf;
    private String healthPdfFileName;
    private String address;
    private double lat;
    private double lng;
    private String homePhone;
    private String nearestHospitalName;
    private String nearestHospitalPhone;
    private String smartwatchDeviceCode;
    private boolean safetyMonitoringEnabled;
    private boolean activeMode;
    private String vitalProfile = "DEFAULT";
    private Integer customMinHr;
    private Integer customMaxHr;
    private Integer customMinSpo2;
    private LocalTime quietHoursStart;
    private LocalTime quietHoursEnd;
    private LocalDateTime lastSafetyConfirmedAt;
    /** Maps to column {@code is_blocked}. */
    private boolean blocked;

    public CareRecipient() {
    }

    public int getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(int recipientId) {
        this.recipientId = recipientId;
    }

    public Integer getElderlyUserId() {
        return elderlyUserId;
    }

    public void setElderlyUserId(Integer elderlyUserId) {
        this.elderlyUserId = elderlyUserId;
    }

    public Integer getGuardianUserId() {
        return guardianUserId;
    }

    public void setGuardianUserId(Integer guardianUserId) {
        this.guardianUserId = guardianUserId;
    }

    public boolean isDependent() {
        return dependent;
    }

    public void setDependent(boolean dependent) {
        this.dependent = dependent;
    }

    public String getLinkStatus() {
        return linkStatus;
    }

    public void setLinkStatus(String linkStatus) {
        this.linkStatus = linkStatus;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getChronicConditions() {
        return chronicConditions;
    }

    public void setChronicConditions(String chronicConditions) {
        this.chronicConditions = chronicConditions;
    }

    public String getAllergies() {
        return allergies;
    }

    public void setAllergies(String allergies) {
        this.allergies = allergies;
    }

    public String getHealthNotes() {
        return healthNotes;
    }

    public void setHealthNotes(String healthNotes) {
        this.healthNotes = healthNotes;
    }

    public String getMedicalExaminationJson() {
        return medicalExaminationJson;
    }

    public void setMedicalExaminationJson(String medicalExaminationJson) {
        this.medicalExaminationJson = medicalExaminationJson;
    }

    public byte[] getProfilePhoto() { return profilePhoto; }
    public void setProfilePhoto(byte[] profilePhoto) { this.profilePhoto = profilePhoto; }
    public String getProfilePhotoContentType() { return profilePhotoContentType; }
    public void setProfilePhotoContentType(String profilePhotoContentType) {
        this.profilePhotoContentType = profilePhotoContentType;
    }
    public byte[] getHealthPdf() { return healthPdf; }
    public void setHealthPdf(byte[] healthPdf) { this.healthPdf = healthPdf; }
    public String getHealthPdfFileName() { return healthPdfFileName; }
    public void setHealthPdfFileName(String healthPdfFileName) { this.healthPdfFileName = healthPdfFileName; }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLng() {
        return lng;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }

    public String getHomePhone() {
        return homePhone;
    }

    public void setHomePhone(String homePhone) {
        this.homePhone = homePhone;
    }

    public String getNearestHospitalName() {
        return nearestHospitalName;
    }

    public void setNearestHospitalName(String nearestHospitalName) {
        this.nearestHospitalName = nearestHospitalName;
    }

    public String getNearestHospitalPhone() {
        return nearestHospitalPhone;
    }

    public void setNearestHospitalPhone(String nearestHospitalPhone) {
        this.nearestHospitalPhone = nearestHospitalPhone;
    }

    public String getSmartwatchDeviceCode() {
        return smartwatchDeviceCode;
    }

    public void setSmartwatchDeviceCode(String smartwatchDeviceCode) {
        this.smartwatchDeviceCode = smartwatchDeviceCode;
    }

    public boolean isSafetyMonitoringEnabled() {
        return safetyMonitoringEnabled;
    }

    public void setSafetyMonitoringEnabled(boolean safetyMonitoringEnabled) {
        this.safetyMonitoringEnabled = safetyMonitoringEnabled;
    }

    public boolean isActiveMode() {
        return activeMode;
    }

    public void setActiveMode(boolean activeMode) {
        this.activeMode = activeMode;
    }

    public String getVitalProfile() {
        return vitalProfile;
    }

    public void setVitalProfile(String vitalProfile) {
        this.vitalProfile = vitalProfile != null && !vitalProfile.isBlank() ? vitalProfile : "DEFAULT";
    }

    public Integer getCustomMinHr() {
        return customMinHr;
    }

    public void setCustomMinHr(Integer customMinHr) {
        this.customMinHr = customMinHr;
    }

    public Integer getCustomMaxHr() {
        return customMaxHr;
    }

    public void setCustomMaxHr(Integer customMaxHr) {
        this.customMaxHr = customMaxHr;
    }

    public Integer getCustomMinSpo2() {
        return customMinSpo2;
    }

    public void setCustomMinSpo2(Integer customMinSpo2) {
        this.customMinSpo2 = customMinSpo2;
    }

    public LocalTime getQuietHoursStart() {
        return quietHoursStart;
    }

    public void setQuietHoursStart(LocalTime quietHoursStart) {
        this.quietHoursStart = quietHoursStart;
    }

    public LocalTime getQuietHoursEnd() {
        return quietHoursEnd;
    }

    public void setQuietHoursEnd(LocalTime quietHoursEnd) {
        this.quietHoursEnd = quietHoursEnd;
    }

    public LocalDateTime getLastSafetyConfirmedAt() {
        return lastSafetyConfirmedAt;
    }

    public void setLastSafetyConfirmedAt(LocalDateTime lastSafetyConfirmedAt) {
        this.lastSafetyConfirmedAt = lastSafetyConfirmedAt;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }
}
