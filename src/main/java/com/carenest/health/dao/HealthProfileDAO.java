package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.CareRecipient;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Tầng DAO của hồ sơ sức khỏe: chịu trách nhiệm chạy SQL và ánh xạ kết quả
 * thành entity CareRecipient. Quyền sở hữu được đưa vào điều kiện SQL,
 * không chỉ kiểm tra ở giao diện.
 */
public class HealthProfileDAO {

<<<<<<< Updated upstream
=======
    private static final String ACTIVE_CAREGIVER_BOOKING_STATUSES =
            "'CONFIRMED', 'PENDING_PAYMENT', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS'";

    /** Kiểm tra cùng một tệp PDF đã được lưu trong hồ sơ thuộc tài khoản này hay chưa. */
    public boolean hasDuplicateHealthPdf(int userId, String role, byte[] pdfBytes) throws SQLException {
        // Tên cột chủ sở hữu chỉ được chọn từ role đã kiểm tra; nội dung PDF vẫn truyền bằng tham số SQL.
        String sql = "SELECT 1 FROM CareRecipients WHERE " + ownerColumn(role)
                + " = ? AND health_pdf IS NOT NULL AND SHA2(health_pdf, 256) = SHA2(?, 256) LIMIT 1";
        // So sánh mã băm SHA-256 ngay trong MySQL, không cần đọc toàn bộ các PDF cũ về bộ nhớ ứng dụng.
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setBytes(2, pdfBytes);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

>>>>>>> Stashed changes
    // Lấy mọi hồ sơ của chủ tài khoản; cột sở hữu được chọn theo vai trò.
    // Truy vấn hồ sơ theo đúng cột chủ sở hữu và đổi mỗi dòng kết quả thành entity CareRecipient.
    public List<CareRecipient> findAllForOwner(int userId, String role) throws SQLException {
        String owner = ownerColumn(role);
        String sql = "SELECT * FROM CareRecipients WHERE " + owner + " = ? ORDER BY full_name";
        List<CareRecipient> recipients = new ArrayList<>();
        // PreparedStatement giúp dữ liệu userId không bị ghép trực tiếp vào câu SQL.
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) recipients.add(mapRow(rs));
            }
        }
        return recipients;
    }

    public List<CareRecipient> findFamilyDependents(int familyUserId) throws SQLException {
        // Chỉ lấy hồ sơ do tài khoản FAMILY tạo, chưa gắn với user ELDERLY.
        String sql = "SELECT * FROM CareRecipients WHERE guardian_user_id = ? AND is_dependent = 1 "
                + "AND elderly_user_id IS NULL ORDER BY full_name";
        List<CareRecipient> recipients = new ArrayList<>();
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, familyUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) recipients.add(mapRow(rs));
            }
        }
        return recipients;
    }

    public CareRecipient findFamilyDependent(int recipientId, int familyUserId) throws SQLException {
        // ID hồ sơ và ID người thân cùng xuất hiện trong WHERE để chặn truy cập chéo.
        String sql = "SELECT * FROM CareRecipients WHERE recipient_id = ? AND guardian_user_id = ? "
                + "AND is_dependent = 1 AND elderly_user_id IS NULL";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, familyUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

<<<<<<< Updated upstream
    /** Caregiver chỉ đọc hồ sơ của ca còn trong giai đoạn được chăm sóc. */
=======
    /** Điều dưỡng chỉ đọc hồ sơ của ca còn trong thời gian chăm sóc và có hợp đồng lao động chính thức. */
>>>>>>> Stashed changes
    public CareRecipient findForAssignedCaregiver(int bookingId, int caregiverUserId) throws SQLException {
        String sql = "SELECT r.* FROM Bookings b JOIN CareRecipients r ON r.recipient_id = b.recipient_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ? "
                + "AND b.booking_status IN ('CONFIRMED', 'PENDING_PAYMENT', 'CHECKIN_PENDING_OVERRIDE', 'IN_PROGRESS')";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

<<<<<<< Updated upstream
=======
    /** Trả loại hợp đồng của điều dưỡng phụ trách ca còn hiệu lực; trả null nếu ca không tồn tại hoặc không thuộc điều dưỡng này. */
    public String findAssignedCaregiverContractType(int bookingId, int caregiverUserId) throws SQLException {
        String sql = "SELECT c.contract_type FROM Bookings b "
                + "JOIN Caregivers c ON c.caregiver_id = b.caregiver_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ? "
                + "AND b.booking_status IN (" + ACTIVE_CAREGIVER_BOOKING_STATUSES + ")";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("contract_type") : null;
            }
        }
    }

>>>>>>> Stashed changes
    public boolean updateFamilyDependent(CareRecipient r, int familyUserId) throws SQLException {
        // Chỉ cập nhật hồ sơ phụ thuộc thuộc FAMILY đang đăng nhập.
        String sql = "UPDATE CareRecipients SET full_name = ?, dob = ?, gender = ?, chronic_conditions = ?, "
                + "allergies = ?, health_notes = ?, medical_examination_json = ?, profile_photo = COALESCE(?, profile_photo), "
                + "profile_photo_content_type = COALESCE(?, profile_photo_content_type), address = ?, lat = ?, lng = ?, "
                + "home_phone = ?, nearest_hospital_name = ?, nearest_hospital_phone = ?, "
                + "health_pdf = COALESCE(?, health_pdf), health_pdf_file_name = COALESCE(?, health_pdf_file_name) "
                + "WHERE recipient_id = ? AND guardian_user_id = ? AND is_dependent = 1 AND elderly_user_id IS NULL";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setProfileFields(ps, r, 1);
            ps.setInt(18, r.getRecipientId());
            ps.setInt(19, familyUserId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean deleteFamilyDependent(int recipientId, int familyUserId) throws SQLException {
        // Chỉ xóa hồ sơ phụ thuộc không có booking hoặc cảnh báo SOS liên quan,
        // nhằm tránh xóa dữ liệu đang được nghiệp vụ khác sử dụng.
        String sql = "DELETE r FROM CareRecipients r WHERE r.recipient_id = ? AND r.guardian_user_id = ? "
                + "AND r.is_dependent = 1 AND r.elderly_user_id IS NULL "
                + "AND NOT EXISTS (SELECT 1 FROM Bookings b WHERE b.recipient_id = r.recipient_id) "
                + "AND NOT EXISTS (SELECT 1 FROM SOSAlerts a WHERE a.recipient_id = r.recipient_id)";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, familyUserId);
            return ps.executeUpdate() == 1;
        }
    }

    // Tìm hồ sơ theo ID và chủ sở hữu để ngăn sửa hồ sơ của tài khoản khác.
    public CareRecipient findByIdForOwner(int recipientId, int userId, String role) throws SQLException {
        String sql = "SELECT * FROM CareRecipients WHERE recipient_id = ? AND " + ownerColumn(role) + " = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, recipientId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    // Tạo hồ sơ mới và gắn trực tiếp với FAMILY hoặc ELDERLY đang đăng nhập.
    // Tạo hồ sơ mới; cột sở hữu và cờ phụ thuộc được xác định bởi role của tài khoản hiện tại.
    public boolean create(CareRecipient r, int userId, String role) throws SQLException {
        // Cột chủ sở hữu do role quyết định; các giá trị còn lại được truyền an toàn qua dấu ?.
        String owner = ownerColumn(role);
        String sql = "INSERT INTO CareRecipients (" + owner + ", is_dependent, link_status, full_name, dob, gender, "
                + "chronic_conditions, allergies, health_notes, medical_examination_json, profile_photo, "
                + "profile_photo_content_type, address, lat, lng, home_phone, nearest_hospital_name, nearest_hospital_phone, "
                + "health_pdf, health_pdf_file_name) "
                + "VALUES (?, ?, 'NONE', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setBoolean(2, "FAMILY".equalsIgnoreCase(role));
            setProfileFields(ps, r, 3);
            // Chỉ coi thao tác thành công khi database thêm đúng một dòng.
            if (ps.executeUpdate() != 1) return false;
            // Lấy khóa tự sinh để Controller/Service có thể dùng recipientId cho bước đồng bộ tiếp theo.
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) r.setRecipientId(keys.getInt(1));
            }
            return true;
        }
    }

    // Cập nhật hồ sơ chỉ khi recipient_id và cột chủ sở hữu cùng khớp.
    // Cập nhật theo cả ID hồ sơ và chủ sở hữu; câu lệnh không thể sửa hồ sơ của tài khoản khác.
    public boolean update(CareRecipient r, int userId, String role) throws SQLException {
        // Điều kiện recipient_id + owner đảm bảo người dùng chỉ sửa hồ sơ của mình.
        String sql = "UPDATE CareRecipients SET full_name = ?, dob = ?, gender = ?, chronic_conditions = ?, "
                + "allergies = ?, health_notes = ?, medical_examination_json = ?, profile_photo = COALESCE(?, profile_photo), "
                + "profile_photo_content_type = COALESCE(?, profile_photo_content_type), address = ?, lat = ?, lng = ?, "
                + "home_phone = ?, nearest_hospital_name = ?, nearest_hospital_phone = ?, "
                + "health_pdf = COALESCE(?, health_pdf), health_pdf_file_name = COALESCE(?, health_pdf_file_name) "
                + "WHERE recipient_id = ? AND "
                + ownerColumn(role) + " = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setProfileFields(ps, r, 1);
            ps.setInt(18, r.getRecipientId());
            ps.setInt(19, userId);
            return ps.executeUpdate() == 1;
        }
    }

    // Gán các trường hồ sơ vào PreparedStatement; start cho phép dùng chung create/update.
    private void setProfileFields(PreparedStatement ps, CareRecipient r, int start) throws SQLException {
        // start cho phép dùng chung hàm gán dữ liệu cho INSERT và UPDATE,
        // vì vị trí các dấu ? của hai câu SQL bắt đầu ở index khác nhau.
        ps.setString(start, r.getFullName());
        if (r.getDob() == null) ps.setNull(start + 1, java.sql.Types.DATE);
        else ps.setDate(start + 1, Date.valueOf(r.getDob()));
        ps.setString(start + 2, r.getGender());
        ps.setString(start + 3, r.getChronicConditions());
        ps.setString(start + 4, r.getAllergies());
        ps.setString(start + 5, r.getHealthNotes());
        ps.setString(start + 6, r.getMedicalExaminationJson());
        if (r.getProfilePhoto() == null) ps.setNull(start + 7, java.sql.Types.BLOB);
        else ps.setBytes(start + 7, r.getProfilePhoto());
        ps.setString(start + 8, r.getProfilePhotoContentType());
        ps.setString(start + 9, r.getAddress());
        ps.setDouble(start + 10, r.getLat());
        ps.setDouble(start + 11, r.getLng());
        ps.setString(start + 12, r.getHomePhone());
        ps.setString(start + 13, r.getNearestHospitalName());
        ps.setString(start + 14, r.getNearestHospitalPhone());
        if (r.getHealthPdf() == null) ps.setNull(start + 15, java.sql.Types.BLOB);
        else ps.setBytes(start + 15, r.getHealthPdf());
        ps.setString(start + 16, r.getHealthPdfFileName());
    }

    // Chuyển một dòng CareRecipients trong ResultSet thành entity CareRecipient.
    // Chuyển từng cột database thành entity để Service tiếp tục đổi sang DTO cho Controller/JSP.
    private CareRecipient mapRow(ResultSet rs) throws SQLException {
        // ResultSet dùng getInt nên cần kiểm tra wasNull cho các khóa ngoại nullable.
        CareRecipient r = new CareRecipient();
        r.setRecipientId(rs.getInt("recipient_id"));
        int elderlyId = rs.getInt("elderly_user_id");
        r.setElderlyUserId(rs.wasNull() ? null : elderlyId);
        int guardianId = rs.getInt("guardian_user_id");
        r.setGuardianUserId(rs.wasNull() ? null : guardianId);
        r.setDependent(rs.getBoolean("is_dependent"));
        r.setLinkStatus(rs.getString("link_status"));
        r.setFullName(rs.getString("full_name"));
        Date dob = rs.getDate("dob");
        r.setDob(dob == null ? null : dob.toLocalDate());
        r.setGender(rs.getString("gender"));
        r.setChronicConditions(rs.getString("chronic_conditions"));
        r.setAllergies(rs.getString("allergies"));
        r.setHealthNotes(rs.getString("health_notes"));
        // Bệnh án chi tiết được lưu dạng JSON; HealthProfileDTO sẽ giải mã JSON khi dựng DTO.
        r.setMedicalExaminationJson(rs.getString("medical_examination_json"));
        r.setProfilePhoto(rs.getBytes("profile_photo"));
        r.setProfilePhotoContentType(rs.getString("profile_photo_content_type"));
        // PDF/ảnh là dữ liệu nhị phân nên lấy bằng getBytes, khác với các trường văn bản.
        r.setHealthPdf(rs.getBytes("health_pdf"));
        r.setHealthPdfFileName(rs.getString("health_pdf_file_name"));
        r.setAddress(rs.getString("address"));
        r.setLat(rs.getDouble("lat"));
        r.setLng(rs.getDouble("lng"));
        r.setHomePhone(rs.getString("home_phone"));
        r.setNearestHospitalName(rs.getString("nearest_hospital_name"));
        r.setNearestHospitalPhone(rs.getString("nearest_hospital_phone"));
        return r;
    }

    // Chỉ cho phép tên cột thuộc chủ tài khoản; tránh nhận cột tùy ý từ request.
    // Trả tên cột sở hữu hợp lệ; tên cột SQL không thể truyền bằng dấu ?, nên bắt buộc dùng danh sách cố định.
    private String ownerColumn(String role) {
        // Tên cột không thể dùng dấu ? trong PreparedStatement,
        // do đó chỉ chọn từ hai giá trị cố định sau khi kiểm tra role.
        if ("FAMILY".equalsIgnoreCase(role)) return "guardian_user_id";
        if ("ELDERLY".equalsIgnoreCase(role)) return "elderly_user_id";
        throw new IllegalArgumentException("Health profiles are only available to FAMILY and ELDERLY users.");
    }
}
