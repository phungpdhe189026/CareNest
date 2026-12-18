package com.carenest.device.controller;

import com.carenest.loyalty.controller.LoyaltyView;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.device.service.DeviceOrderService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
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
        boolean orders = staff || "orders".equals(req.getParameter("tab"));
        try {
            HttpSession session = req.getSession();
            if (session.getAttribute("deviceCsrfToken") == null) session.setAttribute("deviceCsrfToken", UUID.randomUUID().toString());
            req.setAttribute("deviceMessage", session.getAttribute("deviceMessage"));
            session.removeAttribute("deviceMessage");
            req.setAttribute("staffView", staff);
            req.setAttribute("ordersTab", orders);
            req.setAttribute("checkoutReady", service.checkoutReady());
            req.setAttribute("bank", service.bankDetails());
            if (staff) req.setAttribute("availableDeviceCount", service.getAvailableDeviceCount(user));
            if (orders) {
                req.setAttribute("orderLabels", Map.of("PENDING", "Chờ xác nhận", "CONFIRMED", "Đã xác nhận", "DELIVERED", "Đã giao",
                        "CANCELLED", "Đã hủy", "REJECTED", "Đã từ chối", "SHIPPING", "Đang giao"));
                req.setAttribute("paymentLabels", Map.of("UNPAID", "Chưa thanh toán", "PAID", "Đã thanh toán",
                        "REFUND_REQUIRED", "Cần hoàn tiền", "REFUNDED_EXTERNAL", "Đã hoàn tiền ngoài hệ thống"));
                req.setAttribute("orders", service.getOrders(user));
            } else if (!parameter(req, "pay").isEmpty()) {
                Map<String, Object> order = service.getCustomerOrder(user, Integer.parseInt(parameter(req, "pay")));
                if (order == null) {
                    res.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                if (!service.canPayOnline(order)) {
                    res.sendRedirect(req.getContextPath() + req.getServletPath() + "?tab=orders");
                    return;
                }
                req.setAttribute("transfer", order);
            } else {
                LoyaltyView.load(req, user.getUserId(), null);
                var product = service.getProduct();
                req.setAttribute("product", product);
                req.setAttribute("maxOrderQuantity", DeviceOrderService.MAX_ORDER_QUANTITY);
                if (product != null && "AVAILABLE".equals(product.get("status"))) {
                    req.setAttribute("checkoutCode", quote(session, user, product));
                }
                req.setAttribute("defaultAddress", service.defaultAddress(user));
            }
            req.getRequestDispatcher("/WEB-INF/views/device/device-orders.jsp").forward(req, res);
        } catch (NumberFormatException ex) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (SQLException ex) {
            throw new ServletException("Unable to load device orders", ex);
        }
    }

    // Keep separate server-side price snapshots for up to 16 open checkout forms.
    @SuppressWarnings("unchecked")
    private Map<String, Map<String, Object>> quotes(HttpSession session, UserSessionDTO user) {
        String key = "deviceQuotes." + user.getUserId();
        if (session.getAttribute(key) == null) session.setAttribute(key, new java.util.LinkedHashMap<>());
        return (Map<String, Map<String, Object>>) session.getAttribute(key);
    }

    private String quote(HttpSession session, UserSessionDTO user, Map<String, Object> product) {
        String code = "DO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase(Locale.ROOT);
        synchronized (session) {
            var drafts = quotes(session, user);
            if (drafts.size() >= 16) drafts.remove(drafts.keySet().iterator().next());
            drafts.put(code, product);
        }
        return code;
    }

    private static String parameter(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value.trim();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        UserSessionDTO user = authorize(req, res);
        if (user == null) return;
        String action = req.getParameter("action");
        boolean allowed = service.isStaff(user)
                ? List.of("confirm", "reject", "cancel", "unmatched_transfer", "verify_transfer", "receive_cod", "complete", "refund", "expire").contains(action == null ? "" : action)
                : List.of("create", "cancel", "report_transfer").contains(action == null ? "" : action);
        if (!allowed) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Object expected = req.getSession().getAttribute("deviceCsrfToken");
        if (expected == null || !expected.equals(req.getParameter("csrfToken"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            if (!service.checkoutReady()) {
                throw new IllegalStateException("Chức năng đặt hàng đang chờ cập nhật cơ sở dữ liệu.");
            }
            if ("create".equals(action)) {
                Map<String, String> fields = new HashMap<>();
                for (String name : List.of("quantity", "receiverName", "receiverPhone", "deliveryAddress", "note", "paymentMethod")) {
                    fields.put(name, parameter(req, name));
                }
                String code = parameter(req, "checkoutCode");
                Map<String, Object> product;
                synchronized (req.getSession()) {
                    product = quotes(req.getSession(), user).get(code);
                }
                int id = service.createOrder(user, fields, code, product, LoyaltyView.choice(req, user.getUserId()));
                var saved = service.getCustomerOrder(user, id);
                req.getSession().setAttribute("deviceMessage", "Đặt hàng thành công.");
                String next = service.canPayOnline(saved)
                        ? "/payment/vnpay/create?type=DEVICE&id=" + id : req.getServletPath() + "?tab=orders";
                res.sendRedirect(req.getContextPath() + next);
                return;
            } else {
                int id = Integer.parseInt(req.getParameter("id"));
                service.transition(user, id, action, "yes".equals(req.getParameter("acknowledged")));
                req.getSession().setAttribute("deviceMessage", "report_transfer".equals(action)
                        ? "Đã nhận thông báo chuyển khoản. Vui lòng chờ nhân viên đối soát." : "Đã cập nhật đơn hàng.");
                res.sendRedirect(req.getContextPath() + req.getServletPath() + (service.isStaff(user) ? "" : "?tab=orders"));
                return;
            }
        } catch (SecurityException ex) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
        } catch (DeviceOrderService.InvalidOrder ex) {
            req.setAttribute("errors", ex.errors);
            doGet(req, res);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            req.setAttribute("deviceError", ex.getMessage());
            doGet(req, res);
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                req.setAttribute("deviceError", "Dữ liệu đơn hàng bị trùng. Vui lòng tải lại và kiểm tra.");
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
