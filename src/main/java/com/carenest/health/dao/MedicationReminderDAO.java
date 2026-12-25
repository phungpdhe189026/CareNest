package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.health.dto.CareRecipientOptionDTO;
import com.carenest.health.dto.MedicationReminderDTO;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

/**
 * Tầng DAO cho lịch thuốc: mọi phương thức ở đây thực hiện SQL.
 * Truy vấn luôn kèm điều kiện chủ sở hữu để không thể đoán ID rồi xem/sửa
 * lịch thuốc thuộc hồ sơ của tài khoản khác.
 */
public class MedicationReminderDAO {

    /** Lấy danh sách hồ sơ mà người dùng có thể chọn trong màn lịch thuốc. */
    public List<CareRecipientOptionDTO> findRecipients(int userId, String role) throws SQLException {
        // Chỉ chọn tên cột chủ sở hữu từ role đã kiểm tra, không nhận tên cột từ request.
        String owner = ownerColumn(role);
        String sql = "SELECT recipient_id, full_name, is_dependent, elderly_user_id FROM CareRecipients WHERE "
                + owner + " = ? ORDER BY full_name";
        List<CareRecipientOptionDTO> rows = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    // DTO rút gọn: giao diện chỉ cần ID, tên và quyền sửa.
                    CareRecipientOptionDTO dto = new CareRecipientOptionDTO();
                    dto.setRecipientId(rs.getInt("recipient_id"));
                    dto.setFullName(rs.getString("full_name"));
                    // getInt trả 0 cho SQL NULL; wasNull phân biệt hồ sơ có tài khoản ELDERLY hay không.
                    rs.getInt("elderly_user_id");
                    boolean noElderlyAccount = rs.wasNull();
                    boolean dependent = rs.getBoolean("is_dependent");
                    dto.setManageable("ELDERLY".equalsIgnoreCase(role) || (dependent && noElderlyAccount));
                    // ELDERLY quản lý hồ sơ của chính mình. FAMILY chỉ sửa hồ sơ phụ thuộc
                    // do họ tạo; hồ sơ người cao tuổi đã liên kết chỉ được xem.
                    if ("FAMILY".equalsIgnoreCase(role)) {
                        dto.setManageable(dependent && noElderlyAccount);
                    }
                    rows.add(dto);
                }
            }
        }
        return rows;
    }

    /** Lấy lời nhắc đang hoạt động và còn trong thời hạn của một hồ sơ. */
    public List<MedicationReminderDTO> findReminders(int recipientId, int userId, String role) throws SQLException {
        String owner = ownerColumn(role);
        // LEFT JOIN lấy kết quả liều của hôm nay nếu đã ghi nhận;
        // starts_later giúp giao diện phân biệt lịch bắt đầu trong tương lai.
        String sql = "SELECT m.*, c.full_name AS recipient_name, l.status AS today_status, "
                + "(m.start_date > CURRENT_DATE) AS starts_later "
                + "FROM MedicationReminders m JOIN CareRecipients c ON c.recipient_id = m.recipient_id "
                + "LEFT JOIN MedicationIntakeLogs l ON l.reminder_id = m.reminder_id AND l.scheduled_date = CURRENT_DATE "
                + "WHERE m.recipient_id = ? AND c." + owner + " = ? AND m.is_active = 1 "
                + "AND (m.end_date IS NULL OR m.end_date >= CURRENT_DATE) ORDER BY m.reminder_time, m.medication_name";
        List<MedicationReminderDTO> rows = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, recipientId);
            p.setInt(2, userId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) rows.add(mapReminder(rs));
            }
        }
        return rows;
    }

    /** Tìm một lời nhắc theo ID, chỉ khi hồ sơ thuộc phạm vi tài khoản. */
    public MedicationReminderDTO findById(int reminderId, int userId, String role) throws SQLException {
        String owner = ownerColumn(role);
        String sql = "SELECT m.*, c.full_name AS recipient_name FROM MedicationReminders m "
                + "JOIN CareRecipients c ON c.recipient_id = m.recipient_id WHERE m.reminder_id = ? AND c." + owner + " = ?";
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, reminderId);
            p.setInt(2, userId);
            try (ResultSet rs = p.executeQuery()) { return rs.next() ? mapReminder(rs) : null; }
        }
    }

    /** Tạo hoặc sửa lời nhắc; điều kiện owner và familyWriteGuard bảo vệ quyền ghi. */
    public boolean save(MedicationReminderDTO dto, int userId, String role, boolean editing) throws SQLException {
        String owner = ownerColumn(role);
        // Người thân chỉ được ghi lịch vào hồ sơ phụ thuộc chưa gắn tài khoản người cao tuổi.
        String familyWriteGuard = "FAMILY".equalsIgnoreCase(role)
                ? " AND c.is_dependent = 1 AND c.elderly_user_id IS NULL " : "";
        String sql;
        if (editing) {
            // UPDATE gắn bảng hồ sơ để xác minh quyền sở hữu ngay trong câu SQL.
            sql = "UPDATE MedicationReminders m JOIN CareRecipients c ON c.recipient_id = m.recipient_id "
                    + "SET m.medication_name = ?, m.dosage_instruction = ?, m.reminder_time = ?, "
                    + "m.start_date = ?, m.end_date = ?, m.note = ? WHERE m.reminder_id = ? "
                    + "AND c." + owner + " = ? AND m.is_active = 1 " + familyWriteGuard;
        } else {
            // INSERT ... SELECT chỉ tạo bản ghi nếu hồ sơ đích thuộc người đang đăng nhập.
            sql = "INSERT INTO MedicationReminders (recipient_id, created_by_user_id, medication_name, "
                    + "dosage_instruction, reminder_time, start_date, end_date, note) "
                    + "SELECT c.recipient_id, ?, ?, ?, ?, ?, ?, ? FROM CareRecipients c "
                    + "WHERE c.recipient_id = ? AND c." + owner + " = ? " + familyWriteGuard;
        }
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            // Gán tham số theo thứ tự dấu ?; dùng PreparedStatement để tránh nối dữ liệu người dùng vào SQL.
            int i = 1;
            if (editing) {
                p.setString(i++, dto.getMedicationName());
                p.setString(i++, dto.getDosageInstruction());
                p.setTime(i++, Time.valueOf(dto.getReminderTime()));
                p.setDate(i++, Date.valueOf(dto.getStartDate()));
                p.setDate(i++, dto.getEndDate() == null ? null : Date.valueOf(dto.getEndDate()));
                p.setString(i++, dto.getNote());
                p.setInt(i++, dto.getReminderId());
                p.setInt(i, userId);
            } else {
                p.setInt(i++, userId);
                p.setString(i++, dto.getMedicationName());
                p.setString(i++, dto.getDosageInstruction());
                p.setTime(i++, Time.valueOf(dto.getReminderTime()));
                p.setDate(i++, Date.valueOf(dto.getStartDate()));
                p.setDate(i++, dto.getEndDate() == null ? null : Date.valueOf(dto.getEndDate()));
                p.setString(i++, dto.getNote());
                p.setInt(i++, dto.getRecipientId());
                p.setInt(i, userId);
            }
            return p.executeUpdate() == 1;
        }
    }

    /** Tạo hoặc cập nhật lời nhắc từ thuốc và cách dùng đã lưu trong hồ sơ sức khỏe. */
    public boolean syncFromHealthProfile(MedicationReminderDTO dto, int userId, String role) throws SQLException {
        String owner = ownerColumn(role);
        String familyWriteGuard = "FAMILY".equalsIgnoreCase(role)
                ? " AND c.is_dependent = 1 AND c.elderly_user_id IS NULL " : "";
        String updateSql = "UPDATE MedicationReminders m JOIN CareRecipients c ON c.recipient_id = m.recipient_id "
                + "SET m.dosage_instruction = ?, m.note = ? WHERE c.recipient_id = ? AND c." + owner
                + " = ? AND LOWER(m.medication_name) = LOWER(?) AND m.reminder_time = ? AND m.is_active = 1 "
                + familyWriteGuard;
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(updateSql)) {
            p.setString(1, dto.getDosageInstruction());
            p.setString(2, dto.getNote());
            p.setInt(3, dto.getRecipientId());
            p.setInt(4, userId);
            p.setString(5, dto.getMedicationName());
            p.setTime(6, Time.valueOf(dto.getReminderTime()));
            if (p.executeUpdate() > 0) return true;
        }

        String existsSql = "SELECT 1 FROM MedicationReminders m JOIN CareRecipients c "
                + "ON c.recipient_id = m.recipient_id WHERE c.recipient_id = ? AND c." + owner
                + " = ? AND LOWER(m.medication_name) = LOWER(?) AND m.reminder_time = ? AND m.is_active = 1 "
                + familyWriteGuard + " LIMIT 1";
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(existsSql)) {
            p.setInt(1, dto.getRecipientId());
            p.setInt(2, userId);
            p.setString(3, dto.getMedicationName());
            p.setTime(4, Time.valueOf(dto.getReminderTime()));
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) return true;
            }
        }

        String insertSql = "INSERT INTO MedicationReminders (recipient_id, created_by_user_id, medication_name, "
                + "dosage_instruction, reminder_time, start_date, end_date, note) "
                + "SELECT c.recipient_id, ?, ?, ?, ?, ?, NULL, ? FROM CareRecipients c "
                + "WHERE c.recipient_id = ? AND c." + owner + " = ? " + familyWriteGuard;
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(insertSql)) {
            p.setInt(1, userId);
            p.setString(2, dto.getMedicationName());
            p.setString(3, dto.getDosageInstruction());
            p.setTime(4, Time.valueOf(dto.getReminderTime()));
            p.setDate(5, Date.valueOf(dto.getStartDate()));
            p.setString(6, dto.getNote());
            p.setInt(7, dto.getRecipientId());
            p.setInt(8, userId);
            return p.executeUpdate() == 1;
        }
    }

    /** Tắt lời nhắc mà không xóa bản ghi lịch sử. */
    public boolean deactivate(int reminderId, int userId, String role) throws SQLException {
        String owner = ownerColumn(role);
        // Quy tắc quyền sửa của FAMILY giống như khi tạo/cập nhật lời nhắc.
        String familyWriteGuard = "FAMILY".equalsIgnoreCase(role)
                ? " AND c.is_dependent = 1 AND c.elderly_user_id IS NULL " : "";
        String sql = "UPDATE MedicationReminders m JOIN CareRecipients c ON c.recipient_id = m.recipient_id "
                + "SET m.is_active = 0 WHERE m.reminder_id = ? AND c." + owner + " = ? AND m.is_active = 1 "
                + familyWriteGuard;
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, reminderId);
            p.setInt(2, userId);
            return p.executeUpdate() == 1;
        }
    }

    /** Ghi trạng thái liều thuốc hôm nay; cùng một lời nhắc/ngày sẽ được cập nhật. */
    public boolean recordIntake(int reminderId, int userId, String role, String status) throws SQLException {
        String owner = ownerColumn(role);
        String familyWriteGuard = "FAMILY".equalsIgnoreCase(role)
                ? " AND c.is_dependent = 1 AND c.elderly_user_id IS NULL " : "";
        // Chỉ ghi liều trong thời gian lịch có hiệu lực và đúng hồ sơ đang được phép quản lý.
        String sql = "INSERT INTO MedicationIntakeLogs (reminder_id, scheduled_date, status, recorded_by_user_id, recorded_at) "
                + "SELECT m.reminder_id, CURRENT_DATE, ?, ?, CURRENT_TIMESTAMP FROM MedicationReminders m "
                + "JOIN CareRecipients c ON c.recipient_id = m.recipient_id WHERE m.reminder_id = ? "
                + "AND c." + owner + " = ? AND m.is_active = 1 AND m.start_date <= CURRENT_DATE "
                + "AND (m.end_date IS NULL OR m.end_date >= CURRENT_DATE) " + familyWriteGuard
                + "ON DUPLICATE KEY UPDATE status = VALUES(status), recorded_by_user_id = VALUES(recorded_by_user_id), "
                + "recorded_at = CURRENT_TIMESTAMP";
        // Khóa duy nhất reminder/ngày cho phép ON DUPLICATE KEY cập nhật lần ghi gần nhất.
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, status);
            p.setInt(2, userId);
            p.setInt(3, reminderId);
            p.setInt(4, userId);
            int changed = p.executeUpdate();
            return changed == 1 || changed == 2;
        }
    }

    /** Chuyển một dòng kết quả SQL thành DTO cho tầng Service/JSP. */
    private MedicationReminderDTO mapReminder(ResultSet rs) throws SQLException {
        MedicationReminderDTO dto = new MedicationReminderDTO();
        dto.setReminderId(rs.getInt("reminder_id"));
        dto.setRecipientId(rs.getInt("recipient_id"));
        dto.setRecipientName(rs.getString("recipient_name"));
        dto.setMedicationName(rs.getString("medication_name"));
        dto.setDosageInstruction(rs.getString("dosage_instruction"));
        // JDBC Time/Date được đổi sang java.time để phần Java dùng kiểu thời gian hiện đại.
        Time time = rs.getTime("reminder_time");
        dto.setReminderTime(time == null ? null : time.toLocalTime());
        Date start = rs.getDate("start_date");
        Date end = rs.getDate("end_date");
        dto.setStartDate(start == null ? null : start.toLocalDate());
        dto.setEndDate(end == null ? null : end.toLocalDate());
        dto.setNote(rs.getString("note"));
        // Hai cột phụ không có trong mọi truy vấn; nếu thiếu thì dùng giá trị mặc định.
        try { dto.setTodayStatus(rs.getString("today_status")); }
        catch (SQLException ignored) { dto.setTodayStatus(null); }
        try { dto.setStartsLater(rs.getBoolean("starts_later")); }
        catch (SQLException ignored) { dto.setStartsLater(false); }
        return dto;
    }

    /** Chọn cột chủ sở hữu hợp lệ theo vai trò; chặn role ngoài phạm vi chức năng. */
    private String ownerColumn(String role) {
        if ("ELDERLY".equalsIgnoreCase(role)) return "elderly_user_id";
        if ("FAMILY".equalsIgnoreCase(role)) return "guardian_user_id";
        throw new IllegalArgumentException("Medication reminders are only available to customer accounts.");
    }
}
