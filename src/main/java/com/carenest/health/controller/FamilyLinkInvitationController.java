package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.dto.FamilyLinkInvitationDTO;
import com.carenest.health.service.FamilyLinkInvitationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/** Controller UC-03: nguoi than gui loi moi va nguoi cao tuoi chap nhan/tu choi. */
@WebServlet(name = "FamilyLinkInvitationController", urlPatterns = {"/elderly/links", "/family/links"})
public class FamilyLinkInvitationController extends HttpServlet {
    private final FamilyLinkInvitationService service = new FamilyLinkInvitationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        try {
            if ("ELDERLY".equals(user.getRole()) && "/elderly/links".equals(request.getServletPath())) {
                List<FamilyLinkInvitationDTO> invitations = service.pendingForElderly(user.getUserId());
                request.setAttribute("invitations", invitations);
                request.getRequestDispatcher("/WEB-INF/views/elderly/links.jsp").forward(request, response);
            } else if ("FAMILY".equals(user.getRole()) && "/family/links".equals(request.getServletPath())) {
                request.setAttribute("invitations", service.sentByFamily(user.getUserId()));
                request.getRequestDispatcher("/WEB-INF/views/family/links.jsp").forward(request, response);
            } else {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
            }
        } catch (SQLException e) {
            throw new ServletException("Unable to load family link invitations", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        String path = request.getServletPath();
        try {
            if ("FAMILY".equals(user.getRole()) && "/family/links".equals(path)) {
                String result = service.invite(user.getUserId(), request.getParameter("phone"));
                response.sendRedirect(request.getContextPath() + "/family/links?result=" + result);
                return;
            }
            if ("ELDERLY".equals(user.getRole()) && "/elderly/links".equals(path)) {
                int invitationId = Integer.parseInt(request.getParameter("invitationId"));
                boolean accept = "accept".equals(request.getParameter("action"));
                String result = service.respond(invitationId, user.getUserId(), accept);
                response.sendRedirect(request.getContextPath() + "/elderly/links?result=" + result);
                return;
            }
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + path + "?result=notFound");
        } catch (SQLException e) {
            throw new ServletException("Unable to update family link invitation", e);
        }
    }

    private UserSessionDTO currentUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object value = request.getSession(false) == null ? null
                : request.getSession(false).getAttribute("currentUser");
        if (value instanceof UserSessionDTO user) return user;
        response.sendRedirect(request.getContextPath() + "/login");
        return null;
    }
}
