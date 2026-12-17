package com.carenest.health.service;

import com.carenest.health.dao.FamilyLinkInvitationDAO;
import com.carenest.health.dto.FamilyLinkInvitationDTO;
import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Tầng nghiệp vụ cho lời mời kết nối và quyền chia sẻ.
 * Chuẩn hóa dữ liệu đầu vào, giới hạn vai trò rồi giao thao tác lưu/đọc cho DAO.
 */
public class FamilyLinkInvitationService {
    // Chấp nhận số Việt Nam 10 hoặc 11 chữ số, bắt đầu bằng số 0.
    private static final Pattern PHONE = Pattern.compile("^0[0-9]{9,10}$");

    // DAO chịu trách nhiệm đọc/ghi các bảng FamilyLinkInvitations và CareRecipients.
    private final FamilyLinkInvitationDAO dao = new FamilyLinkInvitationDAO();

    /** Lấy các lời mời đang chờ tài khoản người cao tuổi phản hồi. */
    public List<FamilyLinkInvitationDTO> pendingForElderly(int userId) throws SQLException {
        return dao.findPendingForElderly(userId);
    }

    /** Lấy người thân đang được tài khoản người cao tuổi cấp quyền xem hồ sơ. */
    public FamilyLinkInvitationDTO activeShareForElderly(int userId) throws SQLException {
        return dao.findActiveShareForElderly(userId);
    }

    /** Thu hồi quyền chia sẻ do người cao tuổi đã cấp. */
    public String revokeShare(int elderlyUserId) throws SQLException {
        if (elderlyUserId < 1) return "notLinked";
        return dao.revokeShare(elderlyUserId);
    }

    /** Lấy lịch sử lời mời mà tài khoản FAMILY đã gửi. */
    public List<FamilyLinkInvitationDTO> sentByFamily(int userId) throws SQLException {
        return dao.findSentByFamily(userId);
    }

    /** Chuẩn hóa số điện thoại, kiểm tra định dạng rồi yêu cầu DAO tạo lời mời. */
    public String invite(int familyUserId, String phone) throws SQLException {
        // Loại bỏ dấu cách, dấu chấm và dấu gạch ngang người dùng có thể nhập.
        String normalized = phone == null ? "" : phone.trim().replaceAll("[ .-]", "");
        if (!PHONE.matcher(normalized).matches()) return "invalidPhone";
        return dao.create(familyUserId, normalized);
    }

    /** Gửi phản hồi chấp nhận/từ chối cho đúng lời mời đang chờ. */
    public String respond(int invitationId, int elderlyUserId, boolean accept) throws SQLException {
        if (invitationId < 1) return "notFound";
        return dao.respond(invitationId, elderlyUserId, accept);
    }

    /** Hủy lời mời đang chờ do tài khoản FAMILY đã gửi. */
    public String cancel(int invitationId, int familyUserId) throws SQLException {
        if (invitationId < 1 || familyUserId < 1) return "cancelNotFound";
        return dao.cancelPendingByFamily(invitationId, familyUserId);
    }
}
