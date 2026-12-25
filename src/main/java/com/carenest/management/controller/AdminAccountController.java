package com.carenest.management.controller;

import com.carenest.common.entity.User;
import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.Pagination;
import com.carenest.common.util.PasswordUtil;
import com.carenest.management.dao.AdminAccountDAO;
import com.carenest.management.service.AccountValidation;
import com.carenest.management.service.AdminAccountService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@WebServlet("/admin/accounts")
public class AdminAccountController extends HttpServlet {
    private static final List<String> ROLE_FILTERS = List.of("", "MANAGER", "STAFF", "CAREGIVER", "ELDERLY", "FAMILY");
    private static final Set<String> ACTIONS = Set.of("create", "edit", "status");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final AdminAccountDAO dao = new AdminAccountDAO();
    private final AdminAccountService service = new AdminAccountService(dao);

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if (AuthUtil.requireRole(request, response, "ADMIN") == null) return;
        HttpSession session = request.getSession();
        if (session.getAttribute("adminCsrfToken") == null) {
            session.setAttribute("adminCsrfToken", UUID.randomUUID().toString());
        }
        request.setAttribute("accountSuccess", session.getAttribute("accountSuccess"));
        session.removeAttribute("accountSuccess");
        render(request, response, value(request, "mode"));
    }

    private void render(HttpServletRequest request, HttpServletResponse response, String mode)
            throws IOException, ServletException {
        String search = value(request, "q");
        String role = roleFilter(request);
        String status = statusFilter(request);
        request.setAttribute("roleFilters", ROLE_FILTERS);
        request.setAttribute("roleFilter", role);
        request.setAttribute("statusFilter", status);
        request.setAttribute("search", search);
        request.setAttribute("dateFormat", DATE);
        try {
            var counts = dao.getCounts(role, search, status);
            var page = new Pagination(Pagination.parsePage(request.getParameter("page")), counts.get("matched").intValue());
            request.setAttribute("accounts", dao.findAccounts(role, search, status, page));
            request.setAttribute("counts", counts);
            request.setAttribute("pagination", page);
            if (ACTIONS.contains(mode)) {
                if (!"create".equals(mode)) {
                    request.setAttribute("selected", service.requireAccount(accountId(request)));
                }
                request.setAttribute("mode", mode);
            }
        } catch (IllegalArgumentException ex) {
            request.setAttribute("accountError", ex.getMessage());
        } catch (SQLException ex) {
            log("Failed to load managed accounts", ex);
            request.setAttribute("accountError", "Không thể tải dữ liệu tài khoản. Vui lòng thử lại.");
        }
        request.getRequestDispatcher("/WEB-INF/views/admin/accounts.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        if (AuthUtil.requireRole(request, response, "ADMIN") == null) return;
        String expected = (String) request.getSession().getAttribute("adminCsrfToken");
        if (!PasswordUtil.slowEquals(expected, request.getParameter("csrfToken"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String action = value(request, "action");
        if (!ACTIONS.contains(action) || (!"create".equals(action) && request.getParameter("password") != null)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            if ("status".equals(action)) {
                service.changeStatus(accountId(request), value(request, "accountStatus"));
            } else {
                User entered = new User();
                entered.setFullName(value(request, "fullName"));
                entered.setPhone(value(request, "phone"));
                entered.setEmail(value(request, "email"));
                request.setAttribute("entered", entered);
                if ("create".equals(action)) {
                    entered.setStatus(value(request, "accountStatus"));
                    service.createManager(entered, request.getParameter("password"));
                } else {
                    entered.setUserId(accountId(request));
                    service.updateContact(entered);
                }
            }
            request.getSession().setAttribute("accountSuccess", switch (action) {
                case "create" -> "Đã tạo tài khoản Manager.";
                case "status" -> "Đã cập nhật trạng thái tài khoản.";
                default -> "Đã cập nhật thông tin tài khoản.";
            });
            response.sendRedirect(request.getContextPath() + "/admin/accounts?role=" + roleFilter(request)
                    + "&q=" + URLEncoder.encode(value(request, "q"), StandardCharsets.UTF_8)
                    + "&status=" + statusFilter(request) + "&page=" + Pagination.parsePage(request.getParameter("page")));
            return;
        } catch (IllegalArgumentException ex) {
            request.setAttribute("accountError", ex.getMessage());
        } catch (SQLException ex) {
            log("Failed to save managed account", ex);
            request.setAttribute("accountError", ex.getErrorCode() == 1062
                    ? "Email hoặc số điện thoại đã được tài khoản khác sử dụng."
                    : "Không thể lưu tài khoản. Vui lòng thử lại.");
        }
        render(request, response, action);
    }

    private static String roleFilter(HttpServletRequest request) {
        String role = value(request, "role");
        return ROLE_FILTERS.contains(role) ? role : "";
    }

    private static String statusFilter(HttpServletRequest request) {
        String status = value(request, "status");
        return AccountValidation.isValidStatus(status, roleFilter(request)) ? status : "";
    }

    private static int accountId(HttpServletRequest request) {
        try {
            return Integer.parseInt(value(request, "userId"));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Mã tài khoản không hợp lệ.");
        }
    }

    private static String value(HttpServletRequest request, String key) {
        String value = request.getParameter(key);
        return value == null ? "" : value.trim();
    }
}
