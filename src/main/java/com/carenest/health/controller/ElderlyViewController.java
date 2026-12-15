package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.GeoUtil;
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

/**
 * Elderly Smartwatch & Safety monitoring controller ({@code /elderly/smartwatch}).
 * Supports device pairing, threshold monitoring toggles, live JSON telemetry polling,
 * manual SOS triggers, "I'm Okay" confirmations, and immediate family escalation.
 */
@WebServlet(name = "ElderlyViewController", urlPatterns = {
    "/elderly/smartwatch"
})
public class ElderlyViewController extends HttpServlet {

    private final TelemetrySosService service = new TelemetrySosService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = requireElderlyUser(request, response);
        if (user == null) {
            return;
        }

        try {
            SmartwatchOverviewDTO overview = service.loadSmartwatchOverview(user.getUserId());
            if ("json".equalsIgnoreCase(request.getParameter("format"))) {
                response.setContentType("application/json; charset=UTF-8");
                response.getWriter().write(JsonUtil.toJson(overview));
                return;
            }
            request.setAttribute("overview", overview);
            request.getRequestDispatcher("/WEB-INF/views/elderly/smartwatch.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Unable to load Smartwatch monitoring data", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = requireElderlyUser(request, response);
        if (user == null) {
            return;
        }

        String action = request.getParameter("action");
        String redirectBase = request.getContextPath() + "/elderly/smartwatch";
        try {
            if ("bind".equals(action)) {
                String deviceCode = request.getParameter("deviceCode");
                boolean monitor = isChecked(request.getParameter("safetyMonitoringEnabled"));
                boolean activeMode = isChecked(request.getParameter("activeMode"));
                String res = service.bindSmartwatchForElderly(user.getUserId(), deviceCode, monitor, activeMode);
                if ("ok".equals(res)) {
                    response.sendRedirect(redirectBase + "?msg=bound");
                } else {
                    response.sendRedirect(redirectBase + "?err=" + res);
                }
                return;
            }
            if ("settings".equals(action)) {
                boolean monitor = isChecked(request.getParameter("safetyMonitoringEnabled"));
                boolean activeMode = isChecked(request.getParameter("activeMode"));
                service.updateMonitoringSettingsForElderly(user.getUserId(), monitor, activeMode);
                response.sendRedirect(redirectBase + "?msg=settings");
                return;
            }
            if ("update_thresholds".equals(action)) {
                boolean resetDefault = "reset_default".equals(request.getParameter("thresholdMode"));
                String profile = resetDefault ? VitalThresholdPolicy.PROFILE_DEFAULT : request.getParameter("vitalProfile");
                Integer minHr = resetDefault ? null : VitalThresholdPolicy.parseNullableInt(request.getParameter("customMinHr"));
                Integer maxHr = resetDefault ? null : VitalThresholdPolicy.parseNullableInt(request.getParameter("customMaxHr"));
                Integer minSpo2 = resetDefault ? null : VitalThresholdPolicy.parseNullableInt(request.getParameter("customMinSpo2"));
                String res = service.updateVitalThresholdsForElderly(user.getUserId(), profile, minHr, maxHr, minSpo2);
                response.sendRedirect(redirectBase + ("ok".equals(res) ? "?msg=thresholds_saved" : "?err=" + res));
                return;
            }
            if ("unbind".equals(action)) {
                service.unbindSmartwatchForElderly(user.getUserId());
                response.sendRedirect(redirectBase + "?msg=unbound");
                return;
            }
            if ("sos".equals(action)) {
                Double lat = GeoUtil.parseCoordinate(request.getParameter("lat"));
                Double lng = GeoUtil.parseCoordinate(request.getParameter("lng"));
                SosAlertViewDTO created = service.triggerManualSosByElderly(user.getUserId(), lat, lng);
                response.sendRedirect(redirectBase + (created != null ? "?msg=sos_sent" : "?err=not_found"));
                return;
            }
            if ("iam_okay".equals(action)) {
                int alertId = parseIntOrZero(request.getParameter("alertId"));
                boolean ok = alertId > 0 && service.confirmElderlySafe(alertId, user.getUserId());
                response.sendRedirect(redirectBase + (ok ? "?msg=safe_confirmed" : "?err=not_found"));
                return;
            }
            if ("escalate_family".equals(action)) {
                int alertId = parseIntOrZero(request.getParameter("alertId"));
                String res = alertId > 0 ? service.escalateToFamilyByElderly(alertId, user.getUserId()) : "not_found";
                if ("escalated_family".equals(res) || "escalated_staff".equals(res)) {
                    response.sendRedirect(redirectBase + "?msg=" + res);
                } else {
                    response.sendRedirect(redirectBase + "?err=not_found");
                }
                return;
            }
            response.sendRedirect(redirectBase);
        } catch (SQLException e) {
            throw new ServletException("Unable to update Smartwatch / SOS action", e);
        }
    }

    private UserSessionDTO requireElderlyUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        if (!"ELDERLY".equals(user.getRole())) {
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
