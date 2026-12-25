package com.carenest.health.service;

import com.carenest.common.entity.CareRecipient;
import com.carenest.health.dto.HealthExaminationDTO;
import com.carenest.health.dto.HealthProfileDTO;
import com.carenest.health.dao.HealthProfileDAO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
        // Mặc định dùng DAO thật kết nối database của ứng dụng.
        this(new HealthProfileDAO());
    }

    // Constructor package-private để có thể thay DAO khi cần kiểm thử ở cùng package.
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

    /** Lấy hồ sơ phụ thuộc do tài khoản FAMILY hiện tại quản lý. */
    public List<HealthProfileDTO> findFamilyDependents(int familyUserId, String role) throws SQLException {
        requireFamilyRole(role);
        return profileDAO.findFamilyDependents(familyUserId).stream().map(HealthProfileDTO::fromEntity).toList();
    }

    /** Tìm một hồ sơ phụ thuộc và xác minh nó thuộc đúng tài khoản FAMILY. */
    public HealthProfileDTO findFamilyDependent(int recipientId, int familyUserId, String role) throws SQLException {
        requireFamilyRole(role);
        CareRecipient profile = profileDAO.findFamilyDependent(recipientId, familyUserId);
        return profile == null ? null : HealthProfileDTO.fromEntity(profile);
    }

    /**
     * Tạo hoặc cập nhật hồ sơ người phụ thuộc.
     * Khi sửa, giữ nguyên bệnh án chi tiết để form quản lý phụ thuộc
     * không ghi đè những phần không có trong form.
     */
    public String saveFamilyDependent(HealthProfileDTO dto, int familyUserId, String role, boolean editing)
            throws SQLException {
        requireFamilyRole(role);
        String error = validate(dto);
        if (error != null) return error;
        if (dto.getHealthPdf() != null && profileDAO.hasDuplicateHealthPdf(familyUserId, role, dto.getHealthPdf()))
            return "Phiếu PDF này đã có trong hồ sơ của bạn; hãy chọn phiếu khác.";
        CareRecipient entity = dto.toEntity();
        if (editing) {
            CareRecipient existing = profileDAO.findFamilyDependent(entity.getRecipientId(), familyUserId);
            if (existing == null) {
                return "Không tìm thấy hồ sơ người phụ thuộc.";
            }
            if (entity.getProfilePhoto() == null) {
                entity.setProfilePhoto(existing.getProfilePhoto());
                entity.setProfilePhotoContentType(existing.getProfilePhotoContentType());
            }
            entity.setLat(existing.getLat());
            entity.setLng(existing.getLng());
            // Ô người khai không hiển thị trong form; giữ dữ liệu cũ khi sửa hồ sơ.
            if (existing.getMedicalExaminationJson() != null) {
                com.google.gson.Gson gson = new com.google.gson.Gson();
                com.carenest.health.dto.HealthExaminationDTO oldExam = gson.fromJson(
                        existing.getMedicalExaminationJson(), com.carenest.health.dto.HealthExaminationDTO.class);
                com.carenest.health.dto.HealthExaminationDTO newExam = dto.getExamination();
                if (oldExam != null && newExam.getRequesterName() == null) {
                    newExam.setRequesterName(oldExam.getRequesterName());
                    entity.setMedicalExaminationJson(gson.toJson(newExam));
                }
            }
            return profileDAO.updateFamilyDependent(entity, familyUserId)
                    ? null : "Không thể cập nhật hồ sơ. Vui lòng tải lại trang.";
        }
        return profileDAO.create(entity, familyUserId, role)
                ? null : "Không thể thêm hồ sơ người phụ thuộc.";
    }

    /** Xóa hồ sơ phụ thuộc nếu DAO xác nhận hồ sơ thuộc FAMILY và không còn được sử dụng. */
    public boolean deleteFamilyDependent(int recipientId, int familyUserId, String role) throws SQLException {
        requireFamilyRole(role);
        return recipientId > 0 && profileDAO.deleteFamilyDependent(recipientId, familyUserId);
    }

    /**
     * Tải hồ sơ cho điều dưỡng dựa trên booking và caregiver đang đăng nhập.
     * DAO chỉ trả hồ sơ nếu caregiver thuộc Hợp đồng lao động chính thức và booking đang ở trạng thái cho phép xem.
     */
    public HealthProfileDTO findForAssignedCaregiver(int bookingId, int caregiverUserId, String role)
            throws SQLException {
        if (!"CAREGIVER".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Only caregivers may view assigned-care health profiles.");
        }
        CareRecipient profile = profileDAO.findForAssignedCaregiver(bookingId, caregiverUserId);
        return profile == null ? null : HealthProfileDTO.fromEntity(profile);
    }

    /** Kiểm tra loại hợp đồng của điều dưỡng phụ trách ca còn hiệu lực để phân biệt từ chối quyền (403) và không tìm thấy (404). */
    public String findAssignedCaregiverContractType(int bookingId, int caregiverUserId, String role)
            throws SQLException {
        if (!"CAREGIVER".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Only caregivers may view assigned-care health profiles.");
        }
        return profileDAO.findAssignedCaregiverContractType(bookingId, caregiverUserId);
    }

    /** Người cao tuổi chỉ tạo được hồ sơ nếu chưa có hồ sơ cá nhân. */
    public boolean canCreateProfile(int userId, String role) throws SQLException {
        requireCustomerRole(role);
        return !"ELDERLY".equalsIgnoreCase(role) || profileDAO.findAllForOwner(userId, role).isEmpty();
    }

    /**
     * Kiểm tra PDF đã được lưu trong hồ sơ thuộc tài khoản hiện tại hay chưa.
     * Service kiểm tra vai trò và dữ liệu đầu vào trước khi giao phép so sánh cho DAO,
     * nhờ đó Controller quét PDF không cần gọi thẳng lớp truy cập database.
     */
    public boolean hasDuplicateHealthPdf(int userId, String role, byte[] pdfBytes) throws SQLException {
        requireCustomerRole(role);
        if (userId < 1 || pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("Thông tin PDF hoặc tài khoản không hợp lệ.");
        }
        // DAO chỉ tìm bản trùng trong phạm vi hồ sơ mà vai trò/tài khoản này sở hữu hoặc được quản lý.
        return profileDAO.hasDuplicateHealthPdf(userId, role, pdfBytes);
    }

    /**
     * Kiểm tra dữ liệu/quyền và gọi DAO tạo hoặc cập nhật hồ sơ.
     * Trả thông báo lỗi để Controller đưa lại lên form; trả null nếu lưu thành công.
     */
    public String save(HealthProfileDTO profileDTO, int userId, String role, boolean editing) throws SQLException {
        requireCustomerRole(role);
        String error = validate(profileDTO);
        if (error != null) return error;
        if (profileDTO.getHealthPdf() != null
                && profileDAO.hasDuplicateHealthPdf(userId, role, profileDTO.getHealthPdf()))
            return "Phiếu PDF này đã có trong hồ sơ của bạn; hãy chọn phiếu khác.";
        // Chuyển DTO thành entity trước khi truyền xuống DAO.
        CareRecipient profile = profileDTO.toEntity();

        if (editing) {
            CareRecipient existing = profileDAO.findByIdForOwner(profile.getRecipientId(), userId, role);
            if (existing == null) {
                return "Không tìm thấy hồ sơ hoặc bạn không có quyền sửa hồ sơ này.";
            }
            if (profile.getProfilePhoto() == null) {
                profile.setProfilePhoto(existing.getProfilePhoto());
                profile.setProfilePhotoContentType(existing.getProfilePhotoContentType());
            }
            profile.setLat(existing.getLat());
            profile.setLng(existing.getLng());
            return profileDAO.update(profile, userId, role) ? null
                    : "Không thể cập nhật hồ sơ. Vui lòng tải lại trang và thử lại.";
        }

        if ("ELDERLY".equalsIgnoreCase(role) && !profileDAO.findAllForOwner(userId, role).isEmpty()) {
            return "Tài khoản người cao tuổi đã có hồ sơ cá nhân. Hãy cập nhật hồ sơ hiện có.";
        }
        if (!profileDAO.create(profile, userId, role)) {
            return "Không thể tạo hồ sơ. Vui lòng thử lại.";
        }
        profileDTO.setRecipientId(profile.getRecipientId());
        return null;
    }

    // Các quy tắc nhập liệu của UC-05 được đặt ở Service, không để Controller xử lý.
    private String validate(HealthProfileDTO profile) {
        // Kiểm tra dữ liệu trước khi đổi DTO thành entity và gửi xuống DAO.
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
        if (profile.getHealthPdf() != null && (profile.getHealthPdf().length < 5
                || profile.getHealthPdf().length > 5 * 1024 * 1024
                || profile.getHealthPdf()[0] != '%' || profile.getHealthPdf()[1] != 'P'
                || profile.getHealthPdf()[2] != 'D' || profile.getHealthPdf()[3] != 'F'
                || profile.getHealthPdf()[4] != '-'))
            return "Tệp hồ sơ phải là PDF hợp lệ, tối đa 5 MB.";
        String examinationError = validateExamination(profile.getExamination());
        if (examinationError != null) return examinationError;
        return null;
    }

    // Kiểm tra giới hạn trường của mẫu khám chi tiết trước khi đóng gói JSON lưu trữ.
    private String validateExamination(HealthExaminationDTO e) {
        if (e == null) return null;
        // Giới hạn riêng các trường hành chính trong DTO khám.
        if (length(e.getIdentityNumber()) > 30) return "Số giấy tờ tùy thân tối đa 30 ký tự.";
        if (length(e.getIdentityIssuePlace()) > 150) return "Nơi cấp giấy tờ tối đa 150 ký tự.";
        if (length(e.getOccupation()) > 100) return "Nghề nghiệp tối đa 100 ký tự.";
        if (length(e.getRequesterName()) > 100) return "Người khai thông tin tối đa 100 ký tự.";
        if (length(e.getEmergencyContactName()) > 100) return "Tên liên hệ khẩn cấp tối đa 100 ký tự.";
        if (e.getEmergencyContactPhone() != null && !e.getEmergencyContactPhone().isBlank()
                && !PHONE.matcher(e.getEmergencyContactPhone()).matches())
            return "Số điện thoại liên hệ khẩn cấp phải có 10 hoặc 11 chữ số và bắt đầu bằng 0.";
        if (length(e.getIdentityNumber()) > 30 || (e.getIdentityNumber() != null
                && !e.getIdentityNumber().isBlank() && !e.getIdentityNumber().matches("[A-Za-z0-9-]{5,30}")))
            return "Số giấy tờ tùy thân phải có 5–30 chữ/số.";
        if (length(e.getIdentityIssueDate()) > 10 || length(e.getExaminationDate()) > 10)
            return "Ngày cấp và ngày khám phải đúng định dạng ngày.";
        try {
            if (e.getIdentityIssueDate() != null && !e.getIdentityIssueDate().isBlank())
                if (LocalDate.parse(e.getIdentityIssueDate()).isAfter(LocalDate.now()))
                    return "Ngày cấp giấy tờ không được nằm trong tương lai.";
            if (e.getExaminationDate() != null && !e.getExaminationDate().isBlank())
                if (LocalDate.parse(e.getExaminationDate()).isAfter(LocalDate.now()))
                    return "Ngày khám không được nằm trong tương lai.";
        } catch (DateTimeParseException invalidDate) {
            return "Ngày cấp hoặc ngày khám không hợp lệ.";
        }
        if (length(e.getMedicationDosage()) > 500 || length(e.getMedicationTiming()) > 255
                || length(e.getExaminerName()) > 100)
            return "Liều dùng, thời điểm dùng thuốc hoặc tên người khám vượt quá giới hạn.";
        // Các ô ghi chú có chung giới hạn chiều dài.
        String[] notes = {e.getFamilyHistory(), e.getPersonalHistory(), e.getCurrentIllness(),
                e.getCurrentMedications(), e.getPhysicalClassification(), e.getCardiovascularExam(),
                e.getRespiratoryExam(), e.getDigestiveExam(), e.getRenalUrinaryExam(),
                e.getNeurologicalExam(), e.getMentalExam(), e.getOtherClinicalExam(),
                e.getVisionExam(), e.getEyeConditions(), e.getEntExam(), e.getEntConditions(),
                e.getDentalExam(), e.getDentalConditions(), e.getLaboratoryResults(),
                e.getOverallConclusion(), e.getHealthAdvice(), e.getVaccineBcg(), e.getVaccineDpt(),
                e.getVaccineMeasles(), e.getVaccineJapaneseEncephalitis(), e.getVaccineHepatitisB(),
                e.getVaccineOther()};
        for (String note : notes) {
            if (length(note) > 4000) return "Mỗi phần ghi chú khám sức khỏe tối đa 4000 ký tự.";
        }
        if (!validMeasurement(e.getHeightCm(), 250) || !validMeasurement(e.getWeightKg(), 400))
            return "Chiều cao hoặc cân nặng không hợp lệ.";
        if (e.getPulse() != null && !e.getPulse().isBlank()) {
            try {
                int pulse = Integer.parseInt(e.getPulse());
                if (pulse < 20 || pulse > 250) return "Mạch phải từ 20 đến 250 lần/phút.";
            } catch (NumberFormatException invalidPulse) { return "Mạch phải là số nguyên."; }
        }
        if (e.getBloodPressure() != null && !e.getBloodPressure().isBlank()
                && !e.getBloodPressure().matches("[0-9]{2,3}/[0-9]{2,3}"))
            return "Huyết áp phải theo dạng ví dụ 120/80.";
        return null;
    }

    private boolean validMeasurement(String value, int max) {
        // Cho phép bỏ trống; nếu có nhập thì yêu cầu là số dương trong giới hạn.
        if (value == null || value.isBlank()) return true;
        try {
            double number = Double.parseDouble(value);
            return number > 0 && number <= max;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void requireCustomerRole(String role) {
        // Hồ sơ thông thường chỉ phục vụ người cao tuổi và người thân.
        if (!"ELDERLY".equalsIgnoreCase(role) && !"FAMILY".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Health profiles are only available to FAMILY and ELDERLY users.");
        }
    }

    private void requireFamilyRole(String role) {
        // Các thao tác thêm/sửa/xóa người phụ thuộc chỉ dành cho FAMILY.
        if (!"FAMILY".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Only family accounts may manage dependent profiles.");
        }
    }

    private int length(String value) { return value == null ? 0 : value.length(); }
}
