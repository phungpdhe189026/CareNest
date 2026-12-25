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
import java.util.LinkedHashMap;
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
        if (user == null) {
            return;
        }
        renderPage(req, res, user, "orders".equals(req.getParameter("tab")));
    }

    private void renderPage(HttpServletRequest req, HttpServletResponse res, UserSessionDTO user, boolean ordersTab)
            throws ServletException, IOException {
        boolean staff = service.isStaff(user);
        boolean orders = staff || ordersTab;
        try {
            Map<String, Object> transfer = null;
            if (!orders && req.getParameter("pay") != null) {
                Integer id = readOrderId(req, res, "pay");
                if (id != null) {
                    transfer = service.getCustomerOrder(user, id);
                    if (transfer == null) {
                        res.setStatus(HttpServletResponse.SC_NOT_FOUND);
                        req.setAttribute("deviceError", "Không tìm thấy đơn hàng.");
                    } else if (!service.canPayOnline(transfer)) {
                        res.sendRedirect(req.getContextPath() + req.getServletPath() + "?tab=orders");
                        return;
                    }
                }
                orders = transfer == null;
            }
            HttpSession session = req.getSession();
            if (session.getAttribute("deviceCsrfToken") == null) {
                session.setAttribute("deviceCsrfToken", UUID.randomUUID().toString());
            }
            String notice = parameter(req, "notice");
            synchronized (session) {
                Object message = !staff && orders && !notice.isEmpty()
                        ? checkoutMessages(session, user).remove(notice) : session.getAttribute("deviceMessage");
                session.removeAttribute("deviceMessage");
                if (req.getAttribute("deviceError") == null) {
                    req.setAttribute("deviceMessage", message);
                }
            }
            req.setAttribute("staffView", staff);
            req.setAttribute("ordersTab", orders);
            req.setAttribute("checkoutReady", service.checkoutReady());
            req.setAttribute("bank", service.bankDetails());
            if (staff) {
                req.setAttribute("availableDeviceCount", service.getAvailableDeviceCount(user));
            }
            if (orders) {
                req.setAttribute("orderLabels", Map.of("PENDING", "Chờ xác nhận", "CONFIRMED", "Đã xác nhận", "DELIVERED", "Đã giao",
                        "CANCELLED", "Đã hủy", "REJECTED", "Đã từ chối", "SHIPPING", "Đang giao"));
                req.setAttribute("paymentLabels", Map.of("UNPAID", "Chưa thanh toán", "PAID", "Đã thanh toán",
                        "REFUND_REQUIRED", "Cần hoàn tiền", "REFUNDED_EXTERNAL", "Đã hoàn tiền ngoài hệ thống"));
                req.setAttribute("orders", service.getOrders(user));
            } else if (transfer != null) {
                req.setAttribute("transfer", transfer);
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
        } catch (SQLException ex) {
            throw new ServletException("Unable to load device orders", ex);
        }
    }

    // Bound session data even when a form or its redirect is abandoned.
    private static <T> void remember(Map<String, T> entries, String key, T value) {
        if (entries.size() >= 16) {
            entries.remove(entries.keySet().iterator().next());
        }
        entries.put(key, value);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Map<String, Object>> quotes(HttpSession session, UserSessionDTO user) {
        String key = "deviceQuotes." + user.getUserId();
        if (session.getAttribute(key) == null) {
            session.setAttribute(key, new LinkedHashMap<>());
        }
        return (Map<String, Map<String, Object>>) session.getAttribute(key);
    }

    private String quote(HttpSession session, UserSessionDTO user, Map<String, Object> product) {
        String code = "DO-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase(Locale.ROOT);
        synchronized (session) {
            remember(quotes(session, user), code, product);
        }
        return code;
    }

    private static String parameter(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? "" : value.trim();
    }

    private static Integer readOrderId(HttpServletRequest req, HttpServletResponse res, String name) {
        String[] values = req.getParameterValues(name);
        if (values != null && values.length == 1 && values[0].matches("[0-9]+")) {
            try {
                int id = Integer.parseInt(values[0]);
                if (id > 0) {
                    return id;
                }
            } catch (NumberFormatException outOfRange) {
                // The numeric value exceeds the range of the order ID column.
            }
        }
        res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        req.setAttribute("deviceError", "Mã đơn hàng không hợp lệ. Vui lòng kiểm tra lại.");
        return null;
    }

    // Keep each redirect's one-time message separate when multiple tabs submit the same form.
    @SuppressWarnings("unchecked")
    private static Map<String, String> checkoutMessages(HttpSession session, UserSessionDTO user) {
        String key = "deviceCheckoutMessages." + user.getUserId();
        if (session.getAttribute(key) == null) {
            session.setAttribute(key, new LinkedHashMap<String, String>());
        }
        return (Map<String, String>) session.getAttribute(key);
    }

    private static String historyRedirect(HttpServletRequest req, UserSessionDTO user, String message) {
        String token = UUID.randomUUID().toString();
        HttpSession session = req.getSession();
        synchronized (session) {
            remember(checkoutMessages(session, user), token, message);
        }
        return req.getServletPath() + "?tab=orders&notice=" + token;
    }

    private static String existingOrderMessage(String status) {
        return switch (status) {
            case "CONFIRMED" ->
                "Đơn hàng này đã được xác nhận.";
            case "SHIPPING" ->
                "Đơn hàng này đang được giao.";
            case "DELIVERED" ->
                "Đơn hàng này đã được giao thành công.";
            case "CANCELLED" ->
                "Đơn hàng này đã bị hủy. Vui lòng tạo đơn hàng mới.";
            case "REJECTED" ->
                "Đơn hàng này đã bị từ chối. Vui lòng tạo đơn hàng mới.";
            default ->
                "Đơn hàng này đã được ghi nhận.";
        };
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        UserSessionDTO user = authorize(req, res);
        if (user == null) {
            return;
        }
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
                var result = service.createOrder(user, fields, code, product, LoyaltyView.choice(req, user.getUserId()));
                var saved = service.getCustomerOrder(user, result.orderId());
                if (saved == null) {
                    res.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                String message = result.created()
                        ? "Đặt hàng thành công." : existingOrderMessage((String) saved.get("order_status"));
                String next;
                if (result.created() && service.canPayOnline(saved)) {
                    req.getSession().setAttribute("deviceMessage", message);
                    next = "/payment/vnpay/create?type=DEVICE&id=" + result.orderId();
                } else {
                    next = historyRedirect(req, user, message);
                }
                res.sendRedirect(req.getContextPath() + next);
                return;
            } else {
                Integer id = readOrderId(req, res, "id");
                if (id == null) {
                    renderPage(req, res, user, true);
                    return;
                }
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
