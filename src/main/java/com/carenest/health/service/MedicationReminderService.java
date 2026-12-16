package com.carenest.health.service;

import com.carenest.health.dao.MedicationReminderDAO;
import com.carenest.health.dto.CareRecipientOptionDTO;
import com.carenest.health.dto.MedicationReminderDTO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tầng nghiệp vụ của lịch nhắc thuốc.
 * Kiểm tra vai trò và dữ liệu trước khi chuyển yêu cầu tới DAO.
 * Mọi quyền truy cập hồ sơ cũng được ràng buộc lại trong truy vấn DAO.
 */
public class MedicationReminderService {
    // Chỉ chấp nhận hai kết quả ghi nhận liều mà giao diện hỗ trợ.
    private static final Set<String> INTAKE_STATUSES = Set.of("TAKEN", "SKIPPED");
    // Chỉ lấy giờ đồng hồ được ghi rõ (ví dụ 5h, 05:30); không tự đoán giờ từ "trước bữa ăn".
    private static final Pattern EXPLICIT_CLOCK = Pattern.compile(
            "(?<!\\d)([01]?\\d|2[0-3])\\s*(?::\\s*([0-5]\\d)|h\\s*([0-5]\\d)?)(?!\\d)",
            Pattern.CASE_INSENSITIVE);

    // DAO chịu trách nhiệm thực thi SQL; Service không tự mở kết nối DB.
    private final MedicationReminderDAO dao = new MedicationReminderDAO();

    /** Trả về các hồ sơ người dùng có thể xem hoặc quản lý lịch thuốc. */
    public List<CareRecipientOptionDTO> findRecipients(int userId, String role) throws SQLException {
        requireCustomer(role);
        return dao.findRecipients(userId, role);
    }

    /** Lấy lịch còn hiệu lực của một hồ sơ mà tài khoản hiện tại được quyền xem. */
    public List<MedicationReminderDTO> findReminders(int recipientId, int userId, String role) throws SQLException {
        requireCustomer(role);
        return dao.findReminders(recipientId, userId, role);
    }

    /** Lấy một lời nhắc để điền vào form sửa; DAO giới hạn theo chủ sở hữu. */
    public MedicationReminderDTO findReminder(int reminderId, int userId, String role) throws SQLException {
        requireCustomer(role);
        return dao.findById(reminderId, userId, role);
    }

    /**
     * Kiểm tra nội dung và ngày giờ, sau đó tạo mới hoặc cập nhật lời nhắc.
     * @return true nếu DAO thay đổi đúng một bản ghi; false nếu không có quyền/không tìm thấy.
     */
    public boolean save(MedicationReminderDTO dto, int userId, String role, boolean editing) throws SQLException {
        requireCustomer(role);
        // Các trường cốt lõi phải có; ngày kết thúc không được trước ngày bắt đầu.
        if (dto.getRecipientId() < 1 || blank(dto.getMedicationName()) || blank(dto.getDosageInstruction())
                || dto.getReminderTime() == null || dto.getStartDate() == null
                || (dto.getEndDate() != null && dto.getEndDate().isBefore(dto.getStartDate()))) {
            throw new IllegalArgumentException("Vui lòng nhập tên thuốc, hướng dẫn dùng, giờ nhắc và khoảng ngày hợp lệ.");
        }
        // Giới hạn chiều dài để khớp với kiểu cột trong database.
        if (dto.getMedicationName().trim().length() > 150 || dto.getDosageInstruction().trim().length() > 255
                || length(dto.getNote()) > 500) {
            throw new IllegalArgumentException("Một số nội dung vượt quá độ dài cho phép.");
        }
        // Bản ghi sửa cần có ID hợp lệ.
        if (editing && dto.getReminderId() < 1) return false;
        // Chuẩn hóa khoảng trắng trước khi chuyển xuống DAO.
        dto.setMedicationName(dto.getMedicationName().trim());
        dto.setDosageInstruction(dto.getDosageInstruction().trim());
        dto.setNote(dto.getNote() == null || dto.getNote().isBlank() ? null : dto.getNote().trim());
        return dao.save(dto, userId, role, editing);
    }

    /** Đồng bộ thuốc đã quét; mã âm phân biệt giờ thiếu, liều thiếu, nội dung dài và hồ sơ không hợp lệ. */
    public int syncFromHealthProfile(int recipientId, int userId, String role, String medicationName,
                                     String dosageInstruction, String timing) throws SQLException {
        requireCustomer(role);
        if (blank(medicationName)) return 0;
        if (recipientId < 1) return -4;
        if (blank(dosageInstruction)) return -2;
        if (medicationName.trim().length() > 150 || dosageInstruction.trim().length() > 255
                || (timing != null && timing.length() > 500)) return -3;
        LinkedHashSet<LocalTime> times = new LinkedHashSet<>();
        Matcher matcher = EXPLICIT_CLOCK.matcher(timing == null ? "" : timing);
        while (matcher.find()) {
            int hour = Integer.parseInt(matcher.group(1));
            String minuteText = matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
            int minute = minuteText == null ? 0 : Integer.parseInt(minuteText);
            times.add(LocalTime.of(hour, minute));
        }
        if (times.isEmpty()) return -1;

        int synced = 0;
        for (LocalTime time : times) {
            MedicationReminderDTO reminder = new MedicationReminderDTO();
            reminder.setRecipientId(recipientId);
            reminder.setMedicationName(medicationName.trim());
            reminder.setDosageInstruction(dosageInstruction.trim());
            reminder.setReminderTime(time);
            reminder.setStartDate(LocalDate.now());
            reminder.setNote(timing == null || timing.isBlank() ? null : timing.trim());
            if (dao.syncFromHealthProfile(reminder, userId, role)) synced++;
        }
        return synced;
    }

    /** Tắt lời nhắc thay vì xóa, để không làm mất dữ liệu/ghi nhận cũ. */
    public boolean deactivate(int reminderId, int userId, String role) throws SQLException {
        requireCustomer(role);
        return reminderId > 0 && dao.deactivate(reminderId, userId, role);
    }

    /** Ghi nhận liều hôm nay là đã uống (TAKEN) hoặc bỏ qua (SKIPPED). */
    public boolean recordIntake(int reminderId, int userId, String role, String status) throws SQLException {
        requireCustomer(role);
        if (reminderId < 1 || !INTAKE_STATUSES.contains(status)) return false;
        return dao.recordIntake(reminderId, userId, role, status);
    }

    // Lịch nhắc chỉ dành cho người cao tuổi và người thân.
    private void requireCustomer(String role) {
        if (!"ELDERLY".equalsIgnoreCase(role) && !"FAMILY".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Chức năng này chỉ dành cho tài khoản người cao tuổi và người thân.");
        }
    }

    // Tiện ích kiểm tra chuỗi null/rỗng và độ dài chuỗi an toàn.
    private boolean blank(String value) { return value == null || value.isBlank(); }
    private int length(String value) { return value == null ? 0 : value.length(); }
}
