package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.health.dto.FamilyLinkInvitationDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Tầng DAO cho kết nối gia đình.
 * Các thao tác chấp nhận lời mời và thu hồi quyền cập nhật nhiều bản ghi
 * được thực hiện trong transaction để tránh trạng thái chia sẻ dở dang.
 */
public class FamilyLinkInvitationDAO {

    /** Tài khoản người thân hiện đang được người cao tuổi cấp quyền xem hồ sơ. */
    public FamilyLinkInvitationDTO findActiveShareForElderly(int elderlyUserId) throws SQLException {
        // Một dòng CareRecipients có guardian_user_id thể hiện người thân hiện được liên kết.
        String sql = "SELECT r.guardian_user_id, f.full_name AS family_name, f.phone AS family_phone, f.email AS family_email "
                + "FROM CareRecipients r JOIN Users f ON f.user_id = r.guardian_user_id "
                + "WHERE r.elderly_user_id = ? AND r.guardian_user_id IS NOT NULL LIMIT 1";
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, elderlyUserId);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) return null;
                FamilyLinkInvitationDTO dto = new FamilyLinkInvitationDTO();
                dto.setFamilyUserId(rs.getInt("guardian_user_id"));
                dto.setFamilyName(rs.getString("family_name"));
                dto.setFamilyPhone(rs.getString("family_phone"));
                dto.setFamilyEmail(rs.getString("family_email"));
                return dto;
            }
        }
    }

    /** Thu hồi quyền xem bằng cách gỡ guardian khỏi hồ sơ thuộc đúng tài khoản người cao tuổi. */
    public String revokeShare(int elderlyUserId) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            // Tắt auto-commit để đọc và gỡ liên kết thành một thao tác nguyên tử.
            c.setAutoCommit(false);
            try {
                Integer familyUserId = null;
                // Khóa dòng liên kết hiện tại trong lúc thu hồi để tránh cập nhật đồng thời.
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT guardian_user_id FROM CareRecipients WHERE elderly_user_id = ? "
                        + "AND guardian_user_id IS NOT NULL LIMIT 1 FOR UPDATE")) {
                    p.setInt(1, elderlyUserId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (rs.next()) familyUserId = rs.getInt("guardian_user_id");
                    }
                }
                if (familyUserId == null) return rollback(c, "notLinked");
                // Gỡ quyền xem trên hồ sơ của đúng tài khoản người cao tuổi.
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE CareRecipients SET guardian_user_id = NULL, link_status = 'NONE' "
                        + "WHERE elderly_user_id = ? AND guardian_user_id = ?")) {
                    p.setInt(1, elderlyUserId);
                    p.setInt(2, familyUserId);
                    if (p.executeUpdate() == 0) return rollback(c, "notLinked");
                }
                c.commit();
                return "revoked";
            } catch (SQLException e) {
                // Có lỗi giữa chừng thì hoàn tác để DB không rơi vào trạng thái nửa chừng.
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Tìm các lời mời đang chờ gửi đến tài khoản người cao tuổi để họ phản hồi. */
    public List<FamilyLinkInvitationDTO> findPendingForElderly(int elderlyUserId) throws SQLException {
        // Chỉ lấy lời mời đang chờ, mới nhất hiển thị trước.
        String sql = "SELECT i.invitation_id, i.status, i.created_at, f.full_name AS family_name, "
                + "f.phone AS family_phone, f.email AS family_email FROM FamilyLinkInvitations i "
                + "JOIN Users f ON f.user_id = i.family_user_id "
                + "WHERE i.elderly_user_id = ? AND i.status = 'PENDING' ORDER BY i.created_at DESC";
        List<FamilyLinkInvitationDTO> rows = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, elderlyUserId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    // Chuyển từng kết quả thành DTO cho Controller/JSP.
                    FamilyLinkInvitationDTO dto = new FamilyLinkInvitationDTO();
                    dto.setInvitationId(rs.getInt("invitation_id"));
                    dto.setStatus(rs.getString("status"));
                    dto.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    dto.setFamilyName(rs.getString("family_name"));
                    dto.setFamilyPhone(rs.getString("family_phone"));
                    dto.setFamilyEmail(rs.getString("family_email"));
                    rows.add(dto);
                }
            }
        }
        return rows;
    }

    /** Tìm lịch sử lời mời do người thân đang đăng nhập gửi, gồm cả các trạng thái hiện tại. */
    public List<FamilyLinkInvitationDTO> findSentByFamily(int familyUserId) throws SQLException {
        // Danh sách bao gồm cả lời mời đang chờ, đã chấp nhận hoặc bị từ chối.
        String sql = "SELECT i.invitation_id, i.status, i.created_at, e.full_name AS elderly_name, "
                + "e.phone AS elderly_phone FROM FamilyLinkInvitations i "
                + "JOIN Users e ON e.user_id = i.elderly_user_id "
                + "WHERE i.family_user_id = ? ORDER BY i.created_at DESC";
        List<FamilyLinkInvitationDTO> rows = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, familyUserId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    FamilyLinkInvitationDTO dto = new FamilyLinkInvitationDTO();
                    dto.setInvitationId(rs.getInt("invitation_id"));
                    dto.setStatus(rs.getString("status"));
                    dto.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    dto.setElderlyName(rs.getString("elderly_name"));
                    dto.setElderlyPhone(rs.getString("elderly_phone"));
                    rows.add(dto);
                }
            }
        }
        return rows;
    }

<<<<<<< Updated upstream
    /** Tao loi moi neu so dien thoai thuoc mot tai khoan ELDERLY va chua co lien ket. */
=======
    /** Hủy lời mời đang chờ do chính tài khoản FAMILY đã gửi. */
    public String cancelPendingByFamily(int invitationId, int familyUserId) throws SQLException {
        String sql = "DELETE FROM FamilyLinkInvitations "
                + "WHERE invitation_id = ? AND family_user_id = ? AND status = 'PENDING'";
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, invitationId);
            p.setInt(2, familyUserId);
            return p.executeUpdate() == 1 ? "cancelled" : "cancelNotFound";
        }
    }

    /** Tạo lời mời nếu số điện thoại thuộc tài khoản người cao tuổi và hai bên chưa liên kết. */
>>>>>>> Stashed changes
    public String create(int familyUserId, String elderlyPhone) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            // Các bước tìm tài khoản, kiểm tra trùng và tạo lời mời phải cùng thành công.
            c.setAutoCommit(false);
            try {
                int elderlyUserId;
                // Chỉ gửi lời mời đến tài khoản ELDERLY đang hoạt động.
                String findUser = "SELECT user_id FROM Users WHERE phone = ? AND role = 'ELDERLY' AND status = 'ACTIVE'";
                try (PreparedStatement p = c.prepareStatement(findUser)) {
                    p.setString(1, elderlyPhone);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) return rollback(c, "notFound");
                        elderlyUserId = rs.getInt(1);
                    }
                }
                // Không tạo lời mời nếu hai tài khoản đã có quyền chia sẻ.
                if (hasAcceptedLink(c, elderlyUserId)) return rollback(c, "alreadyLinked");
                // Chặn gửi lặp lời mời đang chờ của cùng cặp tài khoản.
                String duplicate = "SELECT invitation_id FROM FamilyLinkInvitations "
                        + "WHERE family_user_id = ? AND elderly_user_id = ? AND status = 'PENDING'";
                try (PreparedStatement p = c.prepareStatement(duplicate)) {
                    p.setInt(1, familyUserId);
                    p.setInt(2, elderlyUserId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (rs.next()) return rollback(c, "duplicate");
                    }
                }
                // Tạo lời mời ở trạng thái PENDING; người cao tuổi phải tự phản hồi.
                String insert = "INSERT INTO FamilyLinkInvitations (family_user_id, elderly_user_id, status) "
                        + "VALUES (?, ?, 'PENDING')";
                try (PreparedStatement p = c.prepareStatement(insert)) {
                    p.setInt(1, familyUserId);
                    p.setInt(2, elderlyUserId);
                    p.executeUpdate();
                }
                c.commit();
                return "sent";
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Chấp nhận hoặc từ chối đúng lời mời gửi đến tài khoản đang đăng nhập. */
    public String respond(int invitationId, int elderlyUserId, boolean accept) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            // Cần transaction để trạng thái invitation và liên kết hồ sơ luôn đồng nhất.
            c.setAutoCommit(false);
            try {
                // Khóa dòng tài khoản người cao tuổi để hai lời mời không thể cùng được chấp nhận đồng thời.
                try (PreparedStatement p = c.prepareStatement("SELECT user_id FROM Users WHERE user_id = ? FOR UPDATE")) {
                    p.setInt(1, elderlyUserId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) return rollback(c, "notFound");
                    }
                }
                int familyUserId;
                // Chỉ lấy lời mời đang chờ và được gửi đúng cho người cao tuổi hiện tại.
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT family_user_id FROM FamilyLinkInvitations WHERE invitation_id = ? "
                        + "AND elderly_user_id = ? AND status = 'PENDING' FOR UPDATE")) {
                    p.setInt(1, invitationId);
                    p.setInt(2, elderlyUserId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) return rollback(c, "notFound");
                        familyUserId = rs.getInt(1);
                    }
                }

                // Nếu chấp nhận thì kiểm tra người cao tuổi chưa cấp quyền cho tài khoản khác.
                if (accept && hasAcceptedLink(c, elderlyUserId)) return rollback(c, "alreadyLinked");
                String status = accept ? "ACCEPTED" : "DECLINED";
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE FamilyLinkInvitations SET status = ?, responded_at = CURRENT_TIMESTAMP "
                        + "WHERE invitation_id = ? AND status = 'PENDING'")) {
                    p.setString(1, status);
                    p.setInt(2, invitationId);
                    if (p.executeUpdate() != 1) return rollback(c, "notFound");
                }

                if (accept) {
                    int updated;
                    // Gắn tài khoản FAMILY vào hồ sơ CareRecipients hiện có.
                    try (PreparedStatement p = c.prepareStatement(
                            "UPDATE CareRecipients SET guardian_user_id = ?, is_dependent = 0, link_status = 'APPROVED' "
                            + "WHERE elderly_user_id = ?")) {
                        p.setInt(1, familyUserId);
                        p.setInt(2, elderlyUserId);
                        updated = p.executeUpdate();
                    }
                    if (updated == 0) {
                        // Nếu hồ sơ người cao tuổi chưa tồn tại, tạo bản ghi liên kết tối thiểu.
                        String insert = "INSERT INTO CareRecipients (elderly_user_id, guardian_user_id, is_dependent, "
                                + "link_status, full_name, address, lat, lng) "
                                + "SELECT user_id, ?, 0, 'APPROVED', full_name, 'Chua cap nhat', 0, 0 "
                                + "FROM Users WHERE user_id = ?";
                        try (PreparedStatement p = c.prepareStatement(insert)) {
                            p.setInt(1, familyUserId);
                            p.setInt(2, elderlyUserId);
                            p.executeUpdate();
                        }
                    }
                }
                c.commit();
                return accept ? "accepted" : "declined";
            } catch (SQLException e) {
                // Hoàn tác cả cập nhật invitation và hồ sơ nếu một bước SQL lỗi.
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // Kiểm tra trong cùng kết nối giao dịch xem người cao tuổi đã có người thân được cấp quyền chưa.
    private boolean hasAcceptedLink(Connection c, int elderlyUserId) throws SQLException {
        // Có guardian_user_id nghĩa là đã tồn tại kết nối được chấp nhận.
        String sql = "SELECT recipient_id FROM CareRecipients WHERE elderly_user_id = ? AND guardian_user_id IS NOT NULL LIMIT 1";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, elderlyUserId);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        }
    }

    // Dùng khi một điều kiện nghiệp vụ không đạt: hoàn tác giao dịch và trả mã để Service/Controller báo kết quả.
    private String rollback(Connection c, String result) throws SQLException {
        // Hoàn tác transaction cho các trường hợp nghiệp vụ cần dừng sớm,
        // đồng thời trả mã kết quả để Service/Controller hiển thị thông báo phù hợp.
        c.rollback();
        return result;
    }
}
