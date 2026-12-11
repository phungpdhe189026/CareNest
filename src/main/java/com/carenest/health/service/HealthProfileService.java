package com.carenest.health.service;

import com.carenest.common.entity.CareRecipient;
import com.carenest.health.dto.HealthExaminationDTO;
import com.carenest.health.dto.HealthProfileDTO;
import com.carenest.health.dao.HealthProfileDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Tầng nghiệp vụ UC-05: kiểm tra vai trò, quyền sở hữu và dữ liệu hồ sơ.
 * Service đổi qua lại giữa DTO dùng ở giao diện và entity dùng ở DAO.
 */
public class HealthProfileService {

    private static final Pattern PHONE = Pattern.compile("^0[0-9]{9,10}$");
    // DAO là tầng duy nhất của UC-05 thực hiện truy vấn SQL.
    private final HealthProfileDAO profileDAO;

    public HealthProfileService() {
        this(new HealthProfileDAO());
    }

    HealthProfileService(HealthProfileDAO profileDAO) {
        this.profileDAO = profileDAO;
    }

    /** Lấy danh sách hồ sơ của người cao tuổi hoặc người nhà đăng nhập. */
    public List<HealthProfileDTO> findProfiles(int userId, String role) throws SQLException {
        requireCustomerRole(role);
        // DAO trả entity; chuyển thành DTO trước khi trả về Controller/JSP.
        return profileDAO.findAllForOwner(userId, role).stream()
                .map(HealthProfileDTO::fromEntity).toList();
    }

    /** Tìm một hồ sơ, đồng thời giới hạn kết quả theo chủ sở hữu. */
    public HealthProfileDTO findProfile(int recipientId, int userId, String role) throws SQLException {
        requireCustomerRole(role);
        CareRecipient profile = profileDAO.findByIdForOwner(recipientId, userId, role);
        return profile == null ? null : HealthProfileDTO.fromEntity(profile);
    }

    /** Dieu duong chi doc ho so day du cua nguoi duoc cham soc trong booking duoc phan cong. */
    public HealthProfileDTO findForAssignedCaregiver(int bookingId, int caregiverUserId, String role)
            throws SQLException {
        if (!"CAREGIVER".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Only caregivers may use the assigned-care health view.");
        }
        if (bookingId < 1 || caregiverUserId < 1) return null;
        CareRecipient recipient = profileDAO.findForAssignedCaregiver(bookingId, caregiverUserId);
        return recipient == null ? null : HealthProfileDTO.fromEntity(recipient);
    }

    public List<HealthProfileDTO> findFamilyDependents(int familyUserId, String role) throws SQLException {
        requireFamilyRole(role);
        return profileDAO.findFamilyDependents(familyUserId).stream().map(HealthProfileDTO::fromEntity).toList();
    }

    public HealthProfileDTO findFamilyDependent(int recipientId, int familyUserId, String role) throws SQLException {
        requireFamilyRole(role);
        CareRecipient profile = profileDAO.findFamilyDependent(recipientId, familyUserId);
        return profile == null ? null : HealthProfileDTO.fromEntity(profile);
    }

    public String saveFamilyDependent(HealthProfileDTO dto, int familyUserId, String role, boolean editing)
            throws SQLException {
        requireFamilyRole(role);
        String error = validate(dto);
        if (error != null) return error;
        CareRecipient entity = dto.toEntity();
        if (editing) {
            CareRecipient existing = profileDAO.findFamilyDependent(entity.getRecipientId(), familyUserId);
            if (existing == null) return "Không tìm thấy hồ sơ người phụ thuộc.";
            entity.setMedicalExaminationJson(existing.getMedicalExaminationJson());
            entity.setNearestHospitalName(existing.getNearestHospitalName());
            entity.setNearestHospitalPhone(existing.getNearestHospitalPhone());
            return profileDAO.updateFamilyDependent(entity, familyUserId)
                    ? null : "Không thể cập nhật hồ sơ. Vui lòng tải lại trang.";
        }
        return profileDAO.create(entity, familyUserId, role) ? null : "Không thể thêm hồ sơ người phụ thuộc.";
    }

    public boolean deleteFamilyDependent(int recipientId, int familyUserId, String role) throws SQLException {
        requireFamilyRole(role);
        return recipientId > 0 && profileDAO.deleteFamilyDependent(recipientId, familyUserId);
    }

    public String findCaregiverNote(int bookingId, int caregiverUserId, String role) throws SQLException {
        requireCaregiverRole(role);
        return profileDAO.findCaregiverNote(bookingId, caregiverUserId);
    }

    public boolean saveCaregiverNote(int bookingId, int caregiverUserId, String note, String role)
            throws SQLException {
        requireCaregiverRole(role);
        if (note == null || note.trim().isEmpty() || note.trim().length() > 2000) return false;
        return profileDAO.saveCaregiverNote(bookingId, caregiverUserId, note.trim());
    }

    /** Người cao tuổi chỉ tạo được hồ sơ nếu chưa có hồ sơ cá nhân. */
    public boolean canCreateProfile(int userId, String role) throws SQLException {
        requireCustomerRole(role);
        return !"ELDERLY".equalsIgnoreCase(role) || profileDAO.findAllForOwner(userId, role).isEmpty();
    }

    /**
     * Kiểm tra dữ liệu/quyền và gọi DAO tạo hoặc cập nhật hồ sơ.
     * Trả thông báo lỗi để Controller đưa lại lên form; trả null nếu lưu thành công.
     */
    public String save(HealthProfileDTO profileDTO, int userId, String role, boolean editing) throws SQLException {
        requireCustomerRole(role);
        String error = validate(profileDTO);
        if (error != null) return error;
        // Chuyển DTO thành entity trước khi truyền xuống DAO.
        CareRecipient profile = profileDTO.toEntity();

        if (editing) {
            if (profileDAO.findByIdForOwner(profile.getRecipientId(), userId, role) == null) {
                return "Không tìm thấy hồ sơ hoặc bạn không có quyền sửa hồ sơ này.";
            }
            return profileDAO.update(profile, userId, role) ? null
                    : "Không thể cập nhật hồ sơ. Vui lòng tải lại trang và thử lại.";
        }

        if ("ELDERLY".equalsIgnoreCase(role) && !profileDAO.findAllForOwner(userId, role).isEmpty()) {
            return "Tài khoản người cao tuổi đã có hồ sơ cá nhân. Hãy cập nhật hồ sơ hiện có.";
        }
        return profileDAO.create(profile, userId, role) ? null
                : "Không thể tạo hồ sơ. Vui lòng thử lại.";
    }

    // Các quy tắc nhập liệu của UC-05 được đặt ở Service, không để Controller xử lý.
    private String validate(HealthProfileDTO profile) {
        if (profile.getFullName().isBlank() || profile.getFullName().length() > 100)
            return "Họ tên là bắt buộc và tối đa 100 ký tự.";
        if (profile.getDob() != null && profile.getDob().isAfter(LocalDate.now()))
            return "Ngày sinh không được nằm trong tương lai.";
        if (profile.getGender() != null && !List.of("MALE", "FEMALE", "OTHER").contains(profile.getGender()))
            return "Vui lòng chọn giới tính hợp lệ.";
        if (length(profile.getChronicConditions()) > 255) return "Tiền sử bệnh tối đa 255 ký tự.";
        if (length(profile.getAllergies()) > 255) return "Dị ứng tối đa 255 ký tự.";
        if (length(profile.getHealthNotes()) > 4000) return "Ghi chú sức khỏe tối đa 4000 ký tự.";
        if (profile.getAddress().isBlank() || profile.getAddress().length() > 255)
            return "Địa chỉ là bắt buộc và tối đa 255 ký tự.";
        if (!Double.isFinite(profile.getLat()) || profile.getLat() < -90 || profile.getLat() > 90
                || !Double.isFinite(profile.getLng()) || profile.getLng() < -180 || profile.getLng() > 180)
            return "Vĩ độ hoặc kinh độ không hợp lệ.";
        if (profile.getHomePhone() != null && !PHONE.matcher(profile.getHomePhone()).matches())
            return "Số điện thoại nhà phải có 10 hoặc 11 chữ số và bắt đầu bằng 0.";
        if (length(profile.getNearestHospitalName()) > 150) return "Tên cơ sở y tế tối đa 150 ký tự.";
        if (profile.getNearestHospitalPhone() != null && !PHONE.matcher(profile.getNearestHospitalPhone()).matches())
            return "Số điện thoại cơ sở y tế chưa hợp lệ.";
        String examinationError = validateExamination(profile.getExamination());
        if (examinationError != null) return examinationError;
        return null;
    }

    // Kiểm tra giới hạn trường của mẫu khám chi tiết trước khi đóng gói JSON lưu trữ.
    private String validateExamination(HealthExaminationDTO e) {
        if (e == null) return null;
        if (length(e.getIdentityNumber()) > 30) return "Số giấy tờ tùy thân tối đa 30 ký tự.";
        if (length(e.getIdentityIssuePlace()) > 150) return "Nơi cấp giấy tờ tối đa 150 ký tự.";
        if (length(e.getOccupation()) > 100) return "Nghề nghiệp tối đa 100 ký tự.";
        String[] notes = {e.getFamilyHistory(), e.getPersonalHistory(), e.getCurrentIllness(),
                e.getCurrentMedications(), e.getPhysicalClassification(), e.getCardiovascularExam(),
                e.getRespiratoryExam(), e.getDigestiveExam(), e.getRenalUrinaryExam(),
                e.getNeurologicalExam(), e.getMentalExam(), e.getOtherClinicalExam(),
                e.getVisionExam(), e.getEyeConditions(), e.getEntExam(), e.getEntConditions(),
                e.getDentalExam(), e.getDentalConditions(), e.getLaboratoryResults(),
                e.getOverallConclusion(), e.getHealthAdvice()};
        for (String note : notes) {
            if (length(note) > 4000) return "Mỗi phần ghi chú khám sức khỏe tối đa 4000 ký tự.";
        }
        if (!validMeasurement(e.getHeightCm(), 250) || !validMeasurement(e.getWeightKg(), 400))
            return "Chiều cao hoặc cân nặng không hợp lệ.";
        if (e.getPulse() != null && !e.getPulse().isBlank()
                && !e.getPulse().matches("[0-9]{1,3}")) return "Mạch phải là số nhịp mỗi phút.";
        if (length(e.getBloodPressure()) > 30) return "Huyết áp tối đa 30 ký tự.";
        return null;
    }

    private boolean validMeasurement(String value, int max) {
        if (value == null || value.isBlank()) return true;
        try {
            double number = Double.parseDouble(value);
            return number > 0 && number <= max;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void requireCustomerRole(String role) {
        if (!"ELDERLY".equalsIgnoreCase(role) && !"FAMILY".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Health profiles are only available to FAMILY and ELDERLY users.");
        }
    }

    private void requireFamilyRole(String role) {
        if (!"FAMILY".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Only family accounts may manage dependent profiles.");
        }
    }

    private void requireCaregiverRole(String role) {
        if (!"CAREGIVER".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Only caregivers may access shift notes.");
        }
    }

    private int length(String value) { return value == null ? 0 : value.length(); }
}
