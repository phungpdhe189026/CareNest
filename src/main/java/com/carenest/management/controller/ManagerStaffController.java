package com.carenest.management.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.User;
import com.carenest.common.util.Pagination;
import com.carenest.common.util.PasswordUtil;
import com.carenest.management.dao.StaffManagementDAO;
import com.carenest.management.service.AccountValidation;
import com.carenest.management.service.StaffManagementService;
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
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Staff actions render the Staff tab of the existing employee management page. */
@WebServlet(name = "ManagerStaffController", urlPatterns = "/manager/staff")
public class ManagerStaffController extends HttpServlet {
    private final StaffManagementDAO dao = new StaffManagementDAO();
    private final StaffManagementService service = new StaffManagementService(dao);

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!authorize(request, response)) return;
        HttpSession session = request.getSession();
        if (session.getAttribute("staffCsrfToken") == null) {
            session.setAttribute("staffCsrfToken", UUID.randomUUID().toString());
        }
        request.setAttribute("activeTab", "staff");
        request.setAttribute("staffDateFormatter", DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String search = value(request, "q");
        request.setAttribute("staffSearch", search);
        String filter = value(request, "status");
        if (!AccountValidation.isValidStatus(filter)) filter = "";
        request.setAttribute("staffStatusFilter", filter);
        for (String key : new String[]{"staffError", "staffSuccess", "staffEntered"}) {
            request.setAttribute(key, session.getAttribute(key));
            session.removeAttribute(key);
        }
        try {
            var counts = dao.getCounts("", search, filter);
            var pagination = new Pagination(Pagination.parsePage(request.getParameter("page")), counts.get("matched").intValue());
            request.setAttribute("staffMembers", dao.findAccounts("", search, filter, pagination));
            request.setAttribute("staffCounts", counts);
            request.setAttribute("pagination", pagination);
            String selected = value(request, "staffId");
            String mode = value(request, "mode");
            if (!selected.isEmpty() && ("edit".equals(mode) || "status".equals(mode))) {
                User staff = service.requireStaff(parseId(selected));
                request.setAttribute("selectedStaff", staff);
                request.setAttribute("staffEditing", "edit".equals(mode));
            }
        } catch (IllegalArgumentException ex) {
            request.setAttribute("staffError", ex.getMessage());
        } catch (SQLException ex) {
            log("Failed to load Staff accounts", ex);
            request.setAttribute("staffError", "Không thể tải dữ liệu Staff. Vui lòng thử lại.");
        }
        request.getRequestDispatcher("/WEB-INF/views/manager/accounts.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!authorize(request, response)) return;
        String expected = (String) request.getSession().getAttribute("staffCsrfToken");
        if (!PasswordUtil.slowEquals(expected, request.getParameter("csrfToken"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String action = value(request, "action");
        if (!"create".equals(action) && !"update".equals(action) && !"status".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        String redirect = listUrl(request);
        Map<String, String> entered = new HashMap<>();
        // Retain only non-secret form values after a validation failure (Post/Redirect/Get).
        for (String field : new String[]{"fullName", "phone", "email", "accountStatus"}) {
            entered.put(field, value(request, field));
        }
        try {
            int id = "create".equals(action) ? 0 : parseId(value(request, "staffId"));
            if ("update".equals(action)) redirect += "&mode=edit&staffId=" + id;
            if ("status".equals(action)) {
                service.changeStatus(id, value(request, "accountStatus"));
            } else {
                User user = new User();
                user.setUserId(id);
                user.setFullName(entered.get("fullName"));
                user.setPhone(entered.get("phone"));
                user.setEmail(entered.get("email"));
                user.setStatus(entered.get("accountStatus"));
                service.save(user, request.getParameter("password"), "create".equals(action));
            }
            request.getSession().setAttribute("staffSuccess", "create".equals(action)
                    ? "Tạo tài khoản Staff thành công!" : "Cập nhật tài khoản Staff thành công!");
            response.sendRedirect(listUrl(request));
            return;
        } catch (IllegalArgumentException ex) {
            request.getSession().setAttribute("staffError", ex.getMessage());
        } catch (SQLException ex) {
            log("Failed to manage Staff account", ex);
            request.getSession().setAttribute("staffError", ex.getErrorCode() == 1062
                    ? "Email hoặc số điện thoại đã được tài khoản khác sử dụng."
                    : "Không thể lưu tài khoản Staff. Vui lòng thử lại.");
        }
        if (!"status".equals(action)) {
            entered.put("action", action);
            request.getSession().setAttribute("staffEntered", entered);
        }
        response.sendRedirect(redirect);
    }

    private boolean authorize(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        UserSessionDTO user = session == null ? null : (UserSessionDTO) session.getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        if (!"MANAGER".equals(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }

    private String listUrl(HttpServletRequest request) {
        int page = Pagination.parsePage(request.getParameter("page"));
        return request.getContextPath() + "/manager/accounts?tab=staff&q="
                + URLEncoder.encode(value(request, "q"), StandardCharsets.UTF_8)
                + "&status=" + URLEncoder.encode(value(request, "status"), StandardCharsets.UTF_8)
                + (page > 1 ? "&page=" + page : "");
    }

    private static String value(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }

    private static int parseId(String raw) {
        try {
            int id = Integer.parseInt(raw);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {
        }
        throw new IllegalArgumentException("Mã Staff không hợp lệ.");
    }
}
