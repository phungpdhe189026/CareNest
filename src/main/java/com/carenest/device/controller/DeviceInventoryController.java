package com.carenest.device.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.device.service.DeviceOrderService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Manager inventory administration; order processing stays on /staff/devices. */
@WebServlet(name = "DeviceInventoryController", urlPatterns = "/manager/devices")
public class DeviceInventoryController extends HttpServlet {
    private final DeviceOrderService service = new DeviceOrderService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(req, res, "MANAGER");
        if (user == null) return;
        if ("orders".equals(req.getParameter("tab"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            HttpSession session = req.getSession();
            if (session.getAttribute("deviceCsrfToken") == null) {
                session.setAttribute("deviceCsrfToken", UUID.randomUUID().toString());
            }
            req.setAttribute("deviceMessage", session.getAttribute("deviceMessage"));
            session.removeAttribute("deviceMessage");
            prepareInventory(req, user);
            req.getRequestDispatcher("/WEB-INF/views/device/devices.jsp").forward(req, res);
        } catch (SQLException ex) {
            throw new ServletException("Unable to load device inventory", ex);
        }
    }

    private void prepareInventory(HttpServletRequest req, UserSessionDTO user) throws SQLException {
        var rows = service.getInventory(user);
        var searchFields = List.of("device_code", "device_name", "model");
        String query = parameter(req, "q");
        String keyword = query.toLowerCase(Locale.ROOT);
        String status = parameter(req, "status");
        String selected = parameter(req, "viewId");
        Map<String, Integer> counts = new HashMap<>();
        List<Map<String, Object>> matches = new ArrayList<>();
        for (var row : rows) {
            String state = (String) row.get("status");
            counts.put(state, counts.getOrDefault(state, 0) + 1);
            if (!status.isEmpty() && !state.equals(status)) continue;
            if (!keyword.isEmpty() && !matchesSearch(row, searchFields, keyword)) continue;
            matches.add(row);
            if (selected.equals(String.valueOf(row.get("device_id")))) req.setAttribute("selectedRow", row);
        }
        req.setAttribute("stockProduct", rows.isEmpty() ? null : rows.get(0));
        req.setAttribute("maxImportQuantity", DeviceOrderService.MAX_IMPORT_QUANTITY);
        req.setAttribute("today", LocalDate.now());
        req.setAttribute("listRows", matches);
        req.setAttribute("listTotal", rows.size());
        req.setAttribute("counts", counts);
        req.setAttribute("search", query);
        req.setAttribute("statusFilter", status);
        req.setAttribute("stockLabels", Map.of("AVAILABLE", "Có sẵn", "RESERVED", "Đã giữ", "SOLD", "Đã bán",
                "MAINTENANCE", "Bảo trì", "DAMAGED", "Hư hỏng", "RETIRED", "Ngừng sử dụng"));
    }

    private static boolean matchesSearch(Map<String, Object> row, List<String> fields, String keyword) {
        for (String field : fields) {
            Object value = row.get(field);
            if (value != null && value.toString().toLowerCase(Locale.ROOT).contains(keyword)) return true;
        }
        return false;
    }

    private static String parameter(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value.trim();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        UserSessionDTO user = AuthUtil.requireRole(req, res, "MANAGER");
        if (user == null) return;
        if (!"import".equals(req.getParameter("action"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Object expected = req.getSession().getAttribute("deviceCsrfToken");
        if (expected == null || !expected.equals(req.getParameter("csrfToken"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            int imported = service.importDevices(user, req.getParameter("quantity"),
                    req.getParameter("deviceName"), req.getParameter("model"), req.getParameter("salePrice"),
                    req.getParameter("importDate"), req.getParameter("notes"));
            req.getSession().setAttribute("deviceMessage", "Đã nhập " + imported + " thiết bị vào kho.");
            String redirect = req.getContextPath() + req.getServletPath();
            if (!parameter(req, "q").isEmpty() || !parameter(req, "status").isEmpty()) {
                redirect += "?q=" + URLEncoder.encode(parameter(req, "q"), StandardCharsets.UTF_8)
                        + "&status=" + URLEncoder.encode(parameter(req, "status"), StandardCharsets.UTF_8);
            }
            res.sendRedirect(redirect);
        } catch (SecurityException ex) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            req.setAttribute("deviceError", ex.getMessage());
            doGet(req, res);
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1364 || ex.getErrorCode() == 1062) {
                req.setAttribute("deviceError", ex.getErrorCode() == 1364
                        ? "Cơ sở dữ liệu kho chưa được cập nhật. Vui lòng liên hệ quản trị viên trước khi nhập kho."
                        : "Mã thiết bị bị trùng. Chưa nhập thiết bị nào trong lô này. Vui lòng thử lại.");
                doGet(req, res);
            } else {
                throw new ServletException("Unable to import devices", ex);
            }
        }
    }
}
