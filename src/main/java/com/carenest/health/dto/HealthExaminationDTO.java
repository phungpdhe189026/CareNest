package com.carenest.health.dto;

import java.io.Serializable;

/**
 * DTO con chứa các mục của biểu mẫu khám sức khỏe chi tiết.
 * Các giá trị được nhóm trong JSON của hồ sơ CareRecipient;
 * dùng String cho ô nhập để giữ nguyên nội dung người dùng điền.
 */
public class HealthExaminationDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    // Hành chính trên phiếu khám.
    private String identityNumber;
    private String identityIssueDate;
    private String identityIssuePlace;
    private String occupation;
    private String emergencyContactName;
    private String emergencyContactPhone;
    // Tiền sử, tình trạng bệnh hiện tại và thuốc đang sử dụng.
    private String familyHistory;
    private String personalHistory;
    // Tình trạng tiêm chủng.
    private String vaccineBcg;
    private String vaccineDpt;
    private String vaccineMeasles;
    private String vaccineJapaneseEncephalitis;
    private String vaccineHepatitisB;
    private String vaccineOther;
    private String currentIllness;
    private String currentMedications;
    private String medicationDosage;
    private String medicationTiming;
    // Chỉ số khám thể lực.
    private String heightCm;
    private String weightKg;
    private String pulse;
    private String bloodPressure;
    private String physicalClassification;
    // Kết quả khám lâm sàng theo từng nhóm chuyên khoa.
    private String cardiovascularExam;
    private String respiratoryExam;
    private String digestiveExam;
    private String renalUrinaryExam;
    private String neurologicalExam;
    private String mentalExam;
    private String otherClinicalExam;
    private String visionExam;
    private String eyeConditions;
    private String entExam;
    private String entConditions;
    private String dentalExam;
    private String dentalConditions;
    // Kết quả xét nghiệm, kết luận và thông tin buổi khám.
    private String laboratoryResults;
    private String overallConclusion;
    private String healthAdvice;
    private String examinationDate;
    private String requesterName;
    private String examinerName;

    public String getIdentityNumber() { return identityNumber; }
    public void setIdentityNumber(String v) { identityNumber = v; }
    public String getIdentityIssueDate() { return identityIssueDate; }
    public void setIdentityIssueDate(String v) { identityIssueDate = v; }
    public String getIdentityIssuePlace() { return identityIssuePlace; }
    public void setIdentityIssuePlace(String v) { identityIssuePlace = v; }
    public String getOccupation() { return occupation; }
    public void setOccupation(String v) { occupation = v; }
    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String v) { emergencyContactName = v; }
    public String getEmergencyContactPhone() { return emergencyContactPhone; }
    public void setEmergencyContactPhone(String v) { emergencyContactPhone = v; }
    public String getFamilyHistory() { return familyHistory; }
    public void setFamilyHistory(String v) { familyHistory = v; }
    public String getPersonalHistory() { return personalHistory; }
    public void setPersonalHistory(String v) { personalHistory = v; }
    public String getVaccineBcg() { return vaccineBcg; }
    public void setVaccineBcg(String v) { vaccineBcg = v; }
    public String getVaccineDpt() { return vaccineDpt; }
    public void setVaccineDpt(String v) { vaccineDpt = v; }
    public String getVaccineMeasles() { return vaccineMeasles; }
    public void setVaccineMeasles(String v) { vaccineMeasles = v; }
    public String getVaccineJapaneseEncephalitis() { return vaccineJapaneseEncephalitis; }
    public void setVaccineJapaneseEncephalitis(String v) { vaccineJapaneseEncephalitis = v; }
    public String getVaccineHepatitisB() { return vaccineHepatitisB; }
    public void setVaccineHepatitisB(String v) { vaccineHepatitisB = v; }
    public String getVaccineOther() { return vaccineOther; }
    public void setVaccineOther(String v) { vaccineOther = v; }
    public String getCurrentIllness() { return currentIllness; }
    public void setCurrentIllness(String v) { currentIllness = v; }
    public String getCurrentMedications() { return currentMedications; }
    public void setCurrentMedications(String v) { currentMedications = v; }
    public String getMedicationDosage() { return medicationDosage; }
    public void setMedicationDosage(String v) { medicationDosage = v; }
    public String getMedicationTiming() { return medicationTiming; }
    public void setMedicationTiming(String v) { medicationTiming = v; }
    public String getHeightCm() { return heightCm; }
    public void setHeightCm(String v) { heightCm = v; }
    public String getWeightKg() { return weightKg; }
    public void setWeightKg(String v) { weightKg = v; }
    public String getPulse() { return pulse; }
    public void setPulse(String v) { pulse = v; }
    public String getBloodPressure() { return bloodPressure; }
    public void setBloodPressure(String v) { bloodPressure = v; }
    public String getPhysicalClassification() { return physicalClassification; }
    public void setPhysicalClassification(String v) { physicalClassification = v; }
    public String getCardiovascularExam() { return cardiovascularExam; }
    public void setCardiovascularExam(String v) { cardiovascularExam = v; }
    public String getRespiratoryExam() { return respiratoryExam; }
    public void setRespiratoryExam(String v) { respiratoryExam = v; }
    public String getDigestiveExam() { return digestiveExam; }
    public void setDigestiveExam(String v) { digestiveExam = v; }
    public String getRenalUrinaryExam() { return renalUrinaryExam; }
    public void setRenalUrinaryExam(String v) { renalUrinaryExam = v; }
    public String getNeurologicalExam() { return neurologicalExam; }
    public void setNeurologicalExam(String v) { neurologicalExam = v; }
    public String getMentalExam() { return mentalExam; }
    public void setMentalExam(String v) { mentalExam = v; }
    public String getOtherClinicalExam() { return otherClinicalExam; }
    public void setOtherClinicalExam(String v) { otherClinicalExam = v; }
    public String getVisionExam() { return visionExam; }
    public void setVisionExam(String v) { visionExam = v; }
    public String getEyeConditions() { return eyeConditions; }
    public void setEyeConditions(String v) { eyeConditions = v; }
    public String getEntExam() { return entExam; }
    public void setEntExam(String v) { entExam = v; }
    public String getEntConditions() { return entConditions; }
    public void setEntConditions(String v) { entConditions = v; }
    public String getDentalExam() { return dentalExam; }
    public void setDentalExam(String v) { dentalExam = v; }
    public String getDentalConditions() { return dentalConditions; }
    public void setDentalConditions(String v) { dentalConditions = v; }
    public String getLaboratoryResults() { return laboratoryResults; }
    public void setLaboratoryResults(String v) { laboratoryResults = v; }
    public String getOverallConclusion() { return overallConclusion; }
    public void setOverallConclusion(String v) { overallConclusion = v; }
    public String getHealthAdvice() { return healthAdvice; }
    public void setHealthAdvice(String v) { healthAdvice = v; }
    public String getExaminationDate() { return examinationDate; }
    public void setExaminationDate(String v) { examinationDate = v; }
    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String v) { requesterName = v; }
    public String getExaminerName() { return examinerName; }
    public void setExaminerName(String v) { examinerName = v; }
}
