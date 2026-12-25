package com.carenest.common.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.Notification;
import com.carenest.common.service.NotificationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Full Notification Center ({@code /notifications}) providing R, U (mark read), and D (delete)
 * over the {@code Notifications} table for all authenticated roles.
 */
@WebServlet(name = "NotificationController", urlPatterns = {"/notifications"})
public class NotificationController extends HttpServlet {

    private final NotificationService service = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = requireUser(request, response);
        if (user == null) {
            return;
        }
        try {
            List<Notification> items = service.getNotificationsForUser(user.getUserId());
            int unreadCount = service.countUnreadNotifications(user.getUserId());
            request.setAttribute("notifications", items);
            request.setAttribute("unreadCount", unreadCount);
            request.getRequestDispatcher("/WEB-INF/views/common/notifications.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load notifications", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = requireUser(request, response);
        if (user == null) {
            return;
        }
        String action = request.getParameter("action");
        String redirectBase = request.getContextPath() + "/notifications";
        try {
            if ("mark_read".equals(action)) {
                int id = parseIntOrZero(request.getParameter("notificationId"));
                if (id > 0) {
                    service.markNotificationRead(id, user.getUserId());
                }
                response.sendRedirect(redirectBase + "?msg=read");
                return;
            }
            if ("mark_all_read".equals(action)) {
                service.markAllNotificationsRead(user.getUserId());
                response.sendRedirect(redirectBase + "?msg=all_read");
                return;
            }
            if ("delete".equals(action)) {
                int id = parseIntOrZero(request.getParameter("notificationId"));
                if (id > 0) {
                    service.deleteNotification(id, user.getUserId());
                }
                response.sendRedirect(redirectBase + "?msg=deleted");
                return;
            }
            if ("clear_read".equals(action)) {
                service.deleteReadNotifications(user.getUserId());
                response.sendRedirect(redirectBase + "?msg=cleared");
                return;
            }
            response.sendRedirect(redirectBase);
        } catch (SQLException e) {
            throw new ServletException("Unable to update notifications", e);
        }
    }

    private UserSessionDTO requireUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        return user;
    }

    private int parseIntOrZero(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (Exception ignored) {
            return 0;
        }
    }
}
