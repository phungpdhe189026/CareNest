package com.carenest.health.dto;

import com.carenest.common.entity.CareRecipient;
import com.google.gson.Gson;
import java.io.Serializable;
import java.time.LocalDate;

/** DTO chứa dữ liệu form và màn hình UC-05, không mang thông tin liên kết database nội bộ. */
public class HealthProfileDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private int recipientId;
    private String fullName;
    private LocalDate dob;
    private String gender;
    private String chronicConditions;
    private String allergies;
    private String healthNotes;
    private String address;
    private String homePhone;
    private String nearestHospitalName;
    private String nearestHospitalPhone;
    private double lat = 10.762622;
    private double lng = 106.660172;
    private HealthExaminationDTO examination = new HealthExaminationDTO();

    // Service dùng hàm này khi chuyển entity DAO trả về thành dữ liệu cho Controller/JSP.
    public static HealthProfileDTO fromEntity(CareRecipient entity) {
        HealthProfileDTO dto = new HealthProfileDTO();
        dto.setRecipientId(entity.getRecipientId());
        dto.setFullName(entity.getFullName());
        dto.setDob(entity.getDob());
        dto.setGender(entity.getGender());
        dto.setChronicConditions(entity.getChronicConditions());
        dto.setAllergies(entity.getAllergies());
        dto.setHealthNotes(entity.getHealthNotes());
        dto.setAddress(entity.getAddress());
        dto.setHomePhone(entity.getHomePhone());
        dto.setNearestHospitalName(entity.getNearestHospitalName());
        dto.setNearestHospitalPhone(entity.getNearestHospitalPhone());
        dto.setLat(entity.getLat());
        dto.setLng(entity.getLng());
        // Đọc các mục khám chi tiết từ JSON lưu cùng hồ sơ; hỗ trợ hồ sơ cũ chưa có dữ liệu.
        if (entity.getMedicalExaminationJson() != null && !entity.getMedicalExaminationJson().isBlank()) {
            HealthExaminationDTO details = new Gson().fromJson(
                    entity.getMedicalExaminationJson(), HealthExaminationDTO.class);
            if (details != null) dto.setExamination(details);
        }
        return dto;
    }

    // Service dùng hàm này trước khi chuyển dữ liệu xuống DAO để lưu.
    public CareRecipient toEntity() {
        CareRecipient entity = new CareRecipient();
        entity.setRecipientId(recipientId);
        entity.setFullName(fullName);
        entity.setDob(dob);
        entity.setGender(gender);
        entity.setChronicConditions(chronicConditions);
        entity.setAllergies(allergies);
        entity.setHealthNotes(healthNotes);
        entity.setAddress(address);
        entity.setHomePhone(homePhone);
        entity.setNearestHospitalName(nearestHospitalName);
        entity.setNearestHospitalPhone(nearestHospitalPhone);
        entity.setLat(lat);
        entity.setLng(lng);
        // Gom các trường khám chi tiết thành JSON để lưu trong cột medical_examination_json.
        entity.setMedicalExaminationJson(new Gson().toJson(examination));
        return entity;
    }

    public int getRecipientId() { return recipientId; }
    public void setRecipientId(int recipientId) { this.recipientId = recipientId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public LocalDate getDob() { return dob; }
    public void setDob(LocalDate dob) { this.dob = dob; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getChronicConditions() { return chronicConditions; }
    public void setChronicConditions(String chronicConditions) { this.chronicConditions = chronicConditions; }
    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }
    public String getHealthNotes() { return healthNotes; }
    public void setHealthNotes(String healthNotes) { this.healthNotes = healthNotes; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getHomePhone() { return homePhone; }
    public void setHomePhone(String homePhone) { this.homePhone = homePhone; }
    public String getNearestHospitalName() { return nearestHospitalName; }
    public void setNearestHospitalName(String nearestHospitalName) { this.nearestHospitalName = nearestHospitalName; }
    public String getNearestHospitalPhone() { return nearestHospitalPhone; }
    public void setNearestHospitalPhone(String nearestHospitalPhone) { this.nearestHospitalPhone = nearestHospitalPhone; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public HealthExaminationDTO getExamination() { return examination; }
    public void setExamination(HealthExaminationDTO examination) {
        this.examination = examination == null ? new HealthExaminationDTO() : examination;
    }
}
