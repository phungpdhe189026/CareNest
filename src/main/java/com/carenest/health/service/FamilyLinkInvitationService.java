package com.carenest.health.service;

import com.carenest.health.dao.FamilyLinkInvitationDAO;
import com.carenest.health.dto.FamilyLinkInvitationDTO;
import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

/** Nghiep vu gui va xu ly loi moi ket noi UC-03. */
public class FamilyLinkInvitationService {
    private static final Pattern PHONE = Pattern.compile("^0[0-9]{9,10}$");
    private final FamilyLinkInvitationDAO dao = new FamilyLinkInvitationDAO();

    public List<FamilyLinkInvitationDTO> pendingForElderly(int userId) throws SQLException {
        return dao.findPendingForElderly(userId);
    }

    public List<FamilyLinkInvitationDTO> sentByFamily(int userId) throws SQLException {
        return dao.findSentByFamily(userId);
    }

    public String invite(int familyUserId, String phone) throws SQLException {
        String normalized = phone == null ? "" : phone.trim().replaceAll("[ .-]", "");
        if (!PHONE.matcher(normalized).matches()) return "invalidPhone";
        return dao.create(familyUserId, normalized);
    }

    public String respond(int invitationId, int elderlyUserId, boolean accept) throws SQLException {
        if (invitationId < 1) return "notFound";
        return dao.respond(invitationId, elderlyUserId, accept);
    }
}
