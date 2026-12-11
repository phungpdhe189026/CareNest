package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.common.entity.CareRecipient;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Tầng truy cập database của UC-05; các phương thức bên dưới làm việc với entity. */
public class HealthProfileDAO {

    // Lấy mọi hồ sơ của chủ tài khoản; cột sở hữu được chọn theo vai trò.
    public List<CareRecipient> findAllForOwner(int userId, String role) throws SQLException {
        String owner = ownerColumn(role);
        String sql = "SELECT * FROM CareRecipients WHERE " + owner + " = ? ORDER BY full_name";
        List<CareRecipient> recipients = new ArrayList<>();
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

    public String findCaregiverNote(int bookingId, int caregiverUserId) throws SQLException {
        ensureCaregiverNoteSchema();
        String sql = "SELECT n.note_text FROM CaregiverShiftNotes n JOIN Bookings b ON b.booking_id = n.booking_id "
                + "WHERE n.booking_id = ? AND n.caregiver_id = ? AND b.caregiver_id = ? "
                + "AND b.booking_status IN ('CONFIRMED', 'IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE')";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverUserId);
            ps.setInt(3, caregiverUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("note_text") : null;
            }
        }
    }

    public boolean saveCaregiverNote(int bookingId, int caregiverUserId, String note) throws SQLException {
        ensureCaregiverNoteSchema();
        String sql = "INSERT INTO CaregiverShiftNotes (booking_id, caregiver_id, note_text) "
                + "SELECT b.booking_id, b.caregiver_id, ? FROM Bookings b WHERE b.booking_id = ? "
                + "AND b.caregiver_id = ? AND b.booking_status IN ('CONFIRMED', 'IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE') "
                + "ON DUPLICATE KEY UPDATE note_text = VALUES(note_text), updated_at = CURRENT_TIMESTAMP";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, note);
            ps.setInt(2, bookingId);
            ps.setInt(3, caregiverUserId);
            return ps.executeUpdate() > 0;
        }
    }

    private void ensureCaregiverNoteSchema() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS CaregiverShiftNotes ("
                + "booking_id INT PRIMARY KEY, caregiver_id INT NOT NULL, note_text VARCHAR(2000) NOT NULL, "
                + "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, "
                + "CONSTRAINT fk_caregiver_shift_note_booking FOREIGN KEY (booking_id) REFERENCES Bookings(booking_id) ON DELETE CASCADE, "
                + "CONSTRAINT fk_caregiver_shift_note_caregiver FOREIGN KEY (caregiver_id) REFERENCES Caregivers(caregiver_id) ON DELETE CASCADE"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    public boolean updateFamilyDependent(CareRecipient r, int familyUserId) throws SQLException {
        String sql = "UPDATE CareRecipients SET full_name = ?, dob = ?, gender = ?, chronic_conditions = ?, "
                + "allergies = ?, health_notes = ?, medical_examination_json = ?, address = ?, lat = ?, lng = ?, "
                + "home_phone = ?, nearest_hospital_name = ?, nearest_hospital_phone = ? "
                + "WHERE recipient_id = ? AND guardian_user_id = ? AND is_dependent = 1 AND elderly_user_id IS NULL";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setProfileFields(ps, r, 1);
            ps.setInt(14, r.getRecipientId());
            ps.setInt(15, familyUserId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean deleteFamilyDependent(int recipientId, int familyUserId) throws SQLException {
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

    // Dieu duong chi doc ho so neu booking do chinh tai khoan do phu trach va chua bi huy.
    public CareRecipient findForAssignedCaregiver(int bookingId, int caregiverUserId) throws SQLException {
        String sql = "SELECT r.* FROM Bookings b JOIN CareRecipients r ON r.recipient_id = b.recipient_id "
                + "WHERE b.booking_id = ? AND b.caregiver_id = ? "
                + "AND b.booking_status IN ('CONFIRMED', 'IN_PROGRESS', 'CHECKIN_PENDING_OVERRIDE')";
        try (Connection conn = DbContext.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            ps.setInt(2, caregiverUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    // Tạo hồ sơ mới và gắn trực tiếp với FAMILY hoặc ELDERLY đang đăng nhập.
    public boolean create(CareRecipient r, int userId, String role) throws SQLException {
        String owner = ownerColumn(role);
        String sql = "INSERT INTO CareRecipients (" + owner + ", is_dependent, link_status, full_name, dob, gender, "
                + "chronic_conditions, allergies, health_notes, medical_examination_json, address, lat, lng, home_phone, "
                + "nearest_hospital_name, nearest_hospital_phone) VALUES (?, ?, 'NONE', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setBoolean(2, "FAMILY".equalsIgnoreCase(role));
            setProfileFields(ps, r, 3);
            return ps.executeUpdate() == 1;
        }
    }

    // Cập nhật hồ sơ chỉ khi recipient_id và cột chủ sở hữu cùng khớp.
    public boolean update(CareRecipient r, int userId, String role) throws SQLException {
        String sql = "UPDATE CareRecipients SET full_name = ?, dob = ?, gender = ?, chronic_conditions = ?, "
                + "allergies = ?, health_notes = ?, medical_examination_json = ?, address = ?, lat = ?, lng = ?, home_phone = ?, "
                + "nearest_hospital_name = ?, nearest_hospital_phone = ? WHERE recipient_id = ? AND "
                + ownerColumn(role) + " = ?";
        try (Connection conn = DbContext.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setProfileFields(ps, r, 1);
            ps.setInt(14, r.getRecipientId());
            ps.setInt(15, userId);
            return ps.executeUpdate() == 1;
        }
    }

    // Gán các trường hồ sơ vào PreparedStatement; start cho phép dùng chung create/update.
    private void setProfileFields(PreparedStatement ps, CareRecipient r, int start) throws SQLException {
        ps.setString(start, r.getFullName());
        if (r.getDob() == null) ps.setNull(start + 1, java.sql.Types.DATE);
        else ps.setDate(start + 1, Date.valueOf(r.getDob()));
        ps.setString(start + 2, r.getGender());
        ps.setString(start + 3, r.getChronicConditions());
        ps.setString(start + 4, r.getAllergies());
        ps.setString(start + 5, r.getHealthNotes());
        ps.setString(start + 6, r.getMedicalExaminationJson());
        ps.setString(start + 7, r.getAddress());
        ps.setDouble(start + 8, r.getLat());
        ps.setDouble(start + 9, r.getLng());
        ps.setString(start + 10, r.getHomePhone());
        ps.setString(start + 11, r.getNearestHospitalName());
        ps.setString(start + 12, r.getNearestHospitalPhone());
    }

    // Chuyển một dòng CareRecipients trong ResultSet thành entity CareRecipient.
    private CareRecipient mapRow(ResultSet rs) throws SQLException {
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
        r.setMedicalExaminationJson(rs.getString("medical_examination_json"));
        r.setAddress(rs.getString("address"));
        r.setLat(rs.getDouble("lat"));
        r.setLng(rs.getDouble("lng"));
        r.setHomePhone(rs.getString("home_phone"));
        r.setNearestHospitalName(rs.getString("nearest_hospital_name"));
        r.setNearestHospitalPhone(rs.getString("nearest_hospital_phone"));
        return r;
    }

    // Chỉ cho phép tên cột thuộc chủ tài khoản; tránh nhận cột tùy ý từ request.
    private String ownerColumn(String role) {
        if ("FAMILY".equalsIgnoreCase(role)) return "guardian_user_id";
        if ("ELDERLY".equalsIgnoreCase(role)) return "elderly_user_id";
        throw new IllegalArgumentException("Health profiles are only available to FAMILY and ELDERLY users.");
    }
}
