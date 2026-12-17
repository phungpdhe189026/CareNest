package com.carenest.common.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.JsonUtil;
import com.carenest.health.dto.NotificationFeedItem;
import com.carenest.health.service.TelemetrySosService;
import com.carenest.management.service.IncidentService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Top-bar live notification feed &amp; Staff badge counter API ({@code /api/notifications}).
 */
@WebServlet(name = "NotificationServlet", urlPatterns = {"/api/notifications", "/api/notifications/mark-read"})
public class NotificationServlet extends HttpServlet {

    private final TelemetrySosService telemetrySosService = new TelemetrySosService();
    private final IncidentService incidentService = new IncidentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"error\":\"unauthorized\"}");
            return;
        }

        String role = user.getRole();
        try {
            if ("STAFF".equals(role)) {
                Map<String, Object> payload = new HashMap<>();
                payload.put("pendingIncidentsCount", incidentService.countPendingStaffIncidents());
                payload.put("pendingSosCount", telemetrySosService.countPendingStaffSosAlerts());
                response.getWriter().write(JsonUtil.toJson(payload));
                return;
            }

            if ("FAMILY".equals(role) || "ELDERLY".equals(role)) {
                LocalDateTime lastReadAt = (LocalDateTime) session.getAttribute("customerNotifReadAt");
                List<NotificationFeedItem> items = telemetrySosService.loadCustomerNotificationFeed(
                        user.getUserId(), lastReadAt);
                long unreadCount = items.stream().filter(i -> !i.isRead()).count();
                Map<String, Object> payload = new HashMap<>();
                payload.put("unreadCount", unreadCount);
                payload.put("items", items);
                response.getWriter().write(JsonUtil.toJson(payload));
                return;
            }

            Map<String, Object> empty = new HashMap<>();
            empty.put("unreadCount", 0);
            empty.put("items", Collections.emptyList());
            response.getWriter().write(JsonUtil.toJson(empty));
        } catch (SQLException e) {
            System.err.println("[NotificationServlet] Failed to load notifications: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\":\"database_error\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("{\"error\":\"unauthorized\"}");
            return;
        }
        session.setAttribute("customerNotifReadAt", LocalDateTime.now());
        try {
            telemetrySosService.markAllNotificationsRead(user.getUserId());
            response.getWriter().write("{\"ok\":true}");
        } catch (SQLException e) {
            System.err.println("[NotificationServlet] Failed to mark notifications read: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\":\"database_error\"}");
        }
    }
}
