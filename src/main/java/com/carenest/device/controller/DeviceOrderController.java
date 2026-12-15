package com.carenest.device.controller;

import com.carenest.auth.dto.UserSessionDTO;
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

@WebServlet(name = "DeviceOrderController", urlPatterns = {"/customer/devices", "/staff/devices"})
public class DeviceOrderController extends HttpServlet {
    private final DeviceOrderService service = new DeviceOrderService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        UserSessionDTO user = authorize(req, res);
        if (user == null) return;
        boolean staff = service.isStaff(user);
        if (staff && "orders".equals(req.getParameter("tab"))) {
            // Old order links can contain a viewId that also identifies a device.
            res.sendRedirect(req.getContextPath() + req.getServletPath());
            return;
        }
        try {
            HttpSession session = req.getSession();
            if (session.getAttribute("deviceCsrfToken") == null) session.setAttribute("deviceCsrfToken", UUID.randomUUID().toString());
            req.setAttribute("deviceMessage", session.getAttribute("deviceMessage"));
            session.removeAttribute("deviceMessage");
            if (staff) {
                prepareInventory(req, user);
            } else {
                req.setAttribute("orderLabels", Map.of("PENDING", "Chờ xác nhận", "CONFIRMED", "Đã xác nhận", "DELIVERED", "Đã giao",
                        "CANCELLED", "Đã hủy", "REJECTED", "Đã từ chối", "SHIPPING", "Đang giao"));
                req.setAttribute("paymentLabels", Map.of("UNPAID", "Chưa thanh toán", "PAID", "Đã thanh toán",
                        "REFUND_REQUIRED", "Cần hoàn tiền", "REFUNDED_EXTERNAL", "Đã hoàn tiền ngoài hệ thống"));
                req.setAttribute("product", service.getProduct());
                req.setAttribute("orders", service.getOrders(user));
            }
            String view = staff ? "/WEB-INF/views/device/devices.jsp" : "/WEB-INF/views/device/device-orders.jsp";
            req.getRequestDispatcher(view).forward(req, res);
        } catch (SQLException ex) {
            throw new ServletException("Unable to load device orders", ex);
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
        UserSessionDTO user = authorize(req, res);
        if (user == null) return;
        Object expected = req.getSession().getAttribute("deviceCsrfToken");
        if (expected == null || !expected.equals(req.getParameter("csrfToken"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            String action = req.getParameter("action");
            if ("create".equals(action)) {
                service.createOrder(user, req.getParameter("receiverName"), req.getParameter("receiverPhone"),
                        req.getParameter("deliveryAddress"), req.getParameter("note"), req.getParameter("paymentMethod"));
                req.getSession().setAttribute("deviceMessage", "Đã tạo đơn. Đơn sẽ được giữ thiết bị khi nhân viên xác nhận.");
            } else if ("import".equals(action)) {
                int imported = service.importDevices(user, req.getParameter("quantity"),
                        req.getParameter("deviceName"), req.getParameter("model"), req.getParameter("salePrice"),
                        req.getParameter("importDate"), req.getParameter("notes"));
                req.getSession().setAttribute("deviceMessage", "Đã nhập " + imported + " thiết bị vào kho.");
            } else {
                int id = Integer.parseInt(req.getParameter("id"));
                service.transition(user, id, action, "yes".equals(req.getParameter("acknowledged")));
                req.getSession().setAttribute("deviceMessage", "Đã cập nhật đơn hàng.");
            }
            String redirect = req.getContextPath() + req.getServletPath();
            if ("import".equals(action) && (!parameter(req, "q").isEmpty() || !parameter(req, "status").isEmpty())) {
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
            if (ex.getErrorCode() == 1364 && "import".equals(req.getParameter("action"))) {
                req.setAttribute("deviceError", "Cơ sở dữ liệu kho chưa được cập nhật. Vui lòng liên hệ quản trị viên trước khi nhập kho.");
                doGet(req, res);
            } else if (ex.getErrorCode() == 1062) {
                req.setAttribute("deviceError", "import".equals(req.getParameter("action"))
                        ? "Mã thiết bị bị trùng. Chưa nhập thiết bị nào trong lô này. Vui lòng thử lại."
                        : "Dữ liệu đơn hàng bị trùng. Vui lòng tải lại và kiểm tra.");
                doGet(req, res);
            } else {
                throw new ServletException("Unable to update device order", ex);
            }
        }
    }

    private UserSessionDTO authorize(HttpServletRequest req, HttpServletResponse res) throws IOException {
        UserSessionDTO user = req.getSession(false) == null ? null : (UserSessionDTO) req.getSession(false).getAttribute("currentUser");
        if (user == null) {
            res.sendRedirect(req.getContextPath() + "/login");
            return null;
        }
        boolean allowed = "/staff/devices".equals(req.getServletPath()) ? service.isStaff(user) : service.isCustomer(user);
        if (!allowed) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return user;
    }
}
