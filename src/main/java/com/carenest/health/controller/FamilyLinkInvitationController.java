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

/**
 * Controller quản lý kết nối chia sẻ giữa người thân (FAMILY)
 * và người cao tuổi (ELDERLY). Nhận request từ hai màn hình riêng,
 * gọi Service xử lý và chuyển kết quả về đúng trang tương ứng.
 * 
 */
@WebServlet(name = "FamilyLinkInvitationController", urlPatterns = {"/elderly/links", "/family/links"})
public class FamilyLinkInvitationController extends HttpServlet {
    private final FamilyLinkInvitationService service = new FamilyLinkInvitationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Mọi trang kết nối đều yêu cầu người dùng đã đăng nhập.
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        try {
            if ("ELDERLY".equals(user.getRole()) && "/elderly/links".equals(request.getServletPath())) {
                // Người cao tuổi xem lời mời đang chờ và người thân đang có quyền chia sẻ.
                List<FamilyLinkInvitationDTO> invitations = service.pendingForElderly(user.getUserId());
                request.setAttribute("invitations", invitations);
                request.setAttribute("activeShare", service.activeShareForElderly(user.getUserId()));
                request.getRequestDispatcher("/WEB-INF/views/elderly/links.jsp").forward(request, response);
            } else if ("FAMILY".equals(user.getRole()) && "/family/links".equals(request.getServletPath())) {
                // Người thân xem các lời mời họ đã gửi và trạng thái từng lời mời.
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
        // Dữ liệu nhập có thể có tiếng Việt; đặt encoding trước khi đọc parameter.
        request.setCharacterEncoding("UTF-8");
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        String path = request.getServletPath();
        try {
            if ("FAMILY".equals(user.getRole()) && "/family/links".equals(path)) {
                if ("cancel".equals(request.getParameter("action"))) {
                    int invitationId = Integer.parseInt(request.getParameter("invitationId"));
                    String result = service.cancel(invitationId, user.getUserId());
                    response.sendRedirect(request.getContextPath() + "/family/links?result=" + result);
                    return;
                }
                // Người thân gửi lời mời bằng số điện thoại tài khoản người cao tuổi.
                String result = service.invite(user.getUserId(), request.getParameter("phone"));
                response.sendRedirect(request.getContextPath() + "/family/links?result=" + result);
                return;
            }
            if ("ELDERLY".equals(user.getRole()) && "/elderly/links".equals(path)) {
                if ("revoke".equals(request.getParameter("action"))) {
                    // Người cao tuổi chủ động thu hồi quyền xem đã cấp cho người thân.
                    String result = service.revokeShare(user.getUserId());
                    response.sendRedirect(request.getContextPath() + "/elderly/links?result=" + result);
                    return;
                }
                // Với action khác, xử lý phản hồi chấp nhận hoặc từ chối một lời mời.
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
        // Lấy thông tin đăng nhập đã được AuthFilter lưu trong session.
        Object value = request.getSession(false) == null ? null
                : request.getSession(false).getAttribute("currentUser");
        if (value instanceof UserSessionDTO user) return user;
        // Chưa đăng nhập thì chuyển đến form login.
        response.sendRedirect(request.getContextPath() + "/login");
        return null;
    }
}
