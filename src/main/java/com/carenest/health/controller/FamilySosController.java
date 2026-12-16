package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.JsonUtil;
import com.carenest.health.dto.SmartwatchOverviewDTO;
import com.carenest.health.dto.SosAlertViewDTO;
import com.carenest.health.service.TelemetrySosService;
import com.carenest.health.service.VitalThresholdPolicy;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Family Tier-2 SOS & remote Smartwatch vitals monitoring controller ({@code /family/sos}).
 */
@WebServlet(name = "FamilySosController", urlPatterns = {"/family/sos"})
public class FamilySosController extends HttpServlet {

    private final TelemetrySosService service = new TelemetrySosService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = requireFamilyUser(request, response);
        if (user == null) {
            return;
        }

        try {
            List<SmartwatchOverviewDTO> overviews = service.loadFamilyMonitoringOverviews(user.getUserId());
            List<SosAlertViewDTO> alerts = service.loadFamilyAlertHistory(user.getUserId());
            if ("json".equalsIgnoreCase(request.getParameter("format"))) {
                Map<String, Object> payload = new HashMap<>();
                payload.put("overviews", overviews);
                payload.put("alerts", alerts);
                response.setContentType("application/json; charset=UTF-8");
                response.getWriter().write(JsonUtil.toJson(payload));
                return;
            }
            request.setAttribute("overviews", overviews);
            request.setAttribute("alerts", alerts);
            request.setAttribute("rules", service.loadHealthRules());
            request.getRequestDispatcher("/WEB-INF/views/family/sos.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load Family SOS monitoring", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = requireFamilyUser(request, response);
        if (user == null) {
            return;
        }

        String action = request.getParameter("action");
        String redirectBase = request.getContextPath() + "/family/sos";
        try {
            if ("bind_dependent".equals(action)) {
                int recipientId = parseIntOrZero(request.getParameter("recipientId"));
                String deviceCode = request.getParameter("deviceCode");
                boolean monitor = isChecked(request.getParameter("safetyMonitoringEnabled"));
                boolean activeMode = isChecked(request.getParameter("activeMode"));
                String res = recipientId > 0
                        ? service.bindSmartwatchForDependent(recipientId, user.getUserId(), deviceCode, monitor, activeMode)
                        : "not_found";
                response.sendRedirect(redirectBase + ("ok".equals(res) ? "?msg=bound" : "?err=" + res));
                return;
            }
            if ("update_thresholds".equals(action)) {
                int recipientId = parseIntOrZero(request.getParameter("recipientId"));
                boolean resetDefault = "reset_default".equals(request.getParameter("thresholdMode"));
                String profile = resetDefault ? VitalThresholdPolicy.PROFILE_DEFAULT : request.getParameter("vitalProfile");
                Integer minHr = resetDefault ? null : VitalThresholdPolicy.parseNullableInt(request.getParameter("customMinHr"));
                Integer maxHr = resetDefault ? null : VitalThresholdPolicy.parseNullableInt(request.getParameter("customMaxHr"));
                Integer minSpo2 = resetDefault ? null : VitalThresholdPolicy.parseNullableInt(request.getParameter("customMinSpo2"));
                boolean monitor = isChecked(request.getParameter("safetyMonitoringEnabled"));
                boolean activeMode = isChecked(request.getParameter("activeMode"));
                String res = recipientId > 0
                        ? service.updateVitalThresholdsForFamily(
                                recipientId, user.getUserId(), profile, minHr, maxHr, minSpo2, monitor, activeMode)
                        : "not_found";
                response.sendRedirect(redirectBase + ("ok".equals(res) ? "?msg=thresholds_saved" : "?err=" + res));
                return;
            }
            if ("trigger_sos".equals(action)) {
                int recipientId = parseIntOrZero(request.getParameter("recipientId"));
                SosAlertViewDTO created = recipientId > 0
                        ? service.triggerManualSosByFamily(recipientId, user.getUserId())
                        : null;
                response.sendRedirect(redirectBase + (created != null ? "?msg=sos_sent" : "?err=not_found"));
                return;
            }
            if ("resolve".equals(action)) {
                int alertId = parseIntOrZero(request.getParameter("alertId"));
                String note = request.getParameter("resolutionNote");
                boolean resolved = alertId > 0 && service.resolveAlertByFamily(alertId, user.getUserId(), note);
                response.sendRedirect(redirectBase + (resolved ? "?msg=resolved" : "?err=not_found"));
                return;
            }
            response.sendRedirect(redirectBase);
        } catch (SQLException e) {
            throw new ServletException("Unable to process Family SOS action", e);
        }
    }

    private UserSessionDTO requireFamilyUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        if (!"FAMILY".equals(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return user;
    }

    private boolean isChecked(String val) {
        return "on".equalsIgnoreCase(val) || "true".equalsIgnoreCase(val) || "1".equals(val);
    }

    private int parseIntOrZero(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (Exception ignored) {
            return 0;
        }
    }
}
