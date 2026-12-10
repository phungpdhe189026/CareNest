package com.carenest.health.dao;

import com.carenest.common.DbContext;
import com.carenest.health.dto.FamilyLinkInvitationDTO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Truy cap du lieu loi moi ket noi giua tai khoan FAMILY va ELDERLY. */
public class FamilyLinkInvitationDAO {

    public List<FamilyLinkInvitationDTO> findPendingForElderly(int elderlyUserId) throws SQLException {
        String sql = "SELECT i.invitation_id, i.status, i.created_at, f.full_name AS family_name, "
                + "f.phone AS family_phone, f.email AS family_email FROM FamilyLinkInvitations i "
                + "JOIN Users f ON f.user_id = i.family_user_id "
                + "WHERE i.elderly_user_id = ? AND i.status = 'PENDING' ORDER BY i.created_at DESC";
        List<FamilyLinkInvitationDTO> rows = new ArrayList<>();
        try (Connection c = DbContext.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, elderlyUserId);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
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

    public List<FamilyLinkInvitationDTO> findSentByFamily(int familyUserId) throws SQLException {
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

    /** Tao loi moi neu so dien thoai thuoc mot tai khoan ELDERLY va chua co lien ket. */
    public String create(int familyUserId, String elderlyPhone) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try {
                int elderlyUserId;
                String findUser = "SELECT user_id FROM Users WHERE phone = ? AND role = 'ELDERLY' AND status = 'ACTIVE'";
                try (PreparedStatement p = c.prepareStatement(findUser)) {
                    p.setString(1, elderlyPhone);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) return rollback(c, "notFound");
                        elderlyUserId = rs.getInt(1);
                    }
                }
                if (hasAcceptedLink(c, elderlyUserId)) return rollback(c, "alreadyLinked");
                String duplicate = "SELECT invitation_id FROM FamilyLinkInvitations "
                        + "WHERE family_user_id = ? AND elderly_user_id = ? AND status = 'PENDING'";
                try (PreparedStatement p = c.prepareStatement(duplicate)) {
                    p.setInt(1, familyUserId);
                    p.setInt(2, elderlyUserId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (rs.next()) return rollback(c, "duplicate");
                    }
                }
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

    /** Chap nhan hoac tu choi dung loi moi gui cho tai khoan dang dang nhap. */
    public String respond(int invitationId, int elderlyUserId, boolean accept) throws SQLException {
        try (Connection c = DbContext.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Khoa tai khoan nguoi cao tuoi de tranh hai loi moi cung duoc chap nhan dong thoi.
                try (PreparedStatement p = c.prepareStatement("SELECT user_id FROM Users WHERE user_id = ? FOR UPDATE")) {
                    p.setInt(1, elderlyUserId);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) return rollback(c, "notFound");
                    }
                }
                int familyUserId;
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
                    try (PreparedStatement p = c.prepareStatement(
                            "UPDATE CareRecipients SET guardian_user_id = ?, is_dependent = 0, link_status = 'APPROVED' "
                            + "WHERE elderly_user_id = ?")) {
                        p.setInt(1, familyUserId);
                        p.setInt(2, elderlyUserId);
                        updated = p.executeUpdate();
                    }
                    if (updated == 0) {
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
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private boolean hasAcceptedLink(Connection c, int elderlyUserId) throws SQLException {
        String sql = "SELECT recipient_id FROM CareRecipients WHERE elderly_user_id = ? AND guardian_user_id IS NOT NULL LIMIT 1";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, elderlyUserId);
            try (ResultSet rs = p.executeQuery()) { return rs.next(); }
        }
    }

    private String rollback(Connection c, String result) throws SQLException {
        c.rollback();
        return result;
    }
}
