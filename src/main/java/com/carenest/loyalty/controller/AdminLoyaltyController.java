package com.carenest.loyalty.controller;

import com.carenest.common.DbContext;
import com.carenest.common.util.*;
import com.carenest.loyalty.dao.LoyaltyReportDAO;
import com.carenest.loyalty.service.LoyaltyService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;

@WebServlet("/admin/loyalty")
public class AdminLoyaltyController extends HttpServlet {

    private final LoyaltyReportDAO reports = new LoyaltyReportDAO();

    private static String filter(HttpServletRequest request, String key, String... allowed) {
        String value = Objects.toString(request.getParameter(key), "");
        if (!List.of(allowed).contains(value)) {
            value = "";
        }
        request.setAttribute(key, value);
        return value;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (AuthUtil.requireRole(request, response, "ADMIN") == null) {
            return;
        }
        var session = request.getSession();
        if (session.getAttribute("rulesToken") == null) {
            session.setAttribute("rulesToken", UUID.randomUUID().toString());
        }
        request.setAttribute("notice", session.getAttribute("rulesNotice"));
        session.removeAttribute("rulesNotice");
        String tab = filter(request, "tab", "history", "settings");
        try (var c = DbContext.getConnection()) {
            request.setAttribute("stats", reports.overview(c));
            request.setAttribute("rules", LoyaltyService.rules(c, false).display(0));
            if (!"settings".equals(tab)) {
                String q = Objects.toString(request.getParameter("q"), "").trim();
                request.setAttribute("q", q);
                int id = 0;
                try {
                    id = Math.max(0, Integer.parseInt(request.getParameter("customer")));
                } catch (NumberFormatException ignored) {
                }
                request.setAttribute("customer", id);
                var result = reports.page(c, "history".equals(tab), q,
                        filter(request, "role", "ELDERLY", "FAMILY"), filter(request, "kind", "EARN", "REDEEM", "REFUND"),
                        filter(request, "source", "BOOKING", "DEVICE_ORDER"), id, Pagination.parsePage(request.getParameter("page")));
                request.setAttribute("entries", result.entries());
                request.setAttribute("pagination", result.pagination());
            }
        } catch (SQLException ex) {
            throw new ServletException("Cannot load loyalty report", ex);
        }
        request.getRequestDispatcher("/WEB-INF/views/admin/loyalty-management.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
        if (AuthUtil.requireRole(request, response, "ADMIN") == null) {
            return;
        }
        var session = request.getSession();
        if (!PasswordUtil.slowEquals((String) session.getAttribute("rulesToken"), request.getParameter("csrfToken"))) {
            response.sendError(403);
            return;
        }
        try {
            var rules = new LoyaltyService.Rules("1".equals(request.getParameter("enabled")) ? 1 : 0,
                    Integer.parseInt(request.getParameter("unit")), Integer.parseInt(request.getParameter("step")),
                    Integer.parseInt(request.getParameter("value")), Integer.parseInt(request.getParameter("cap")));
            LoyaltyService.save(rules);
            session.setAttribute("rulesNotice", "Đã lưu cấu hình tích điểm.");
            response.sendRedirect(request.getContextPath() + "/admin/loyalty?tab=settings");
        } catch (IllegalArgumentException | SQLException e) {
            if (e instanceof SQLException) {
                log("Failed to save loyalty settings", e);
            }
            request.setAttribute("rulesError", e instanceof SQLException ? "Chưa lưu được cấu hình. Vui lòng thử lại."
                    : "Nhập số nguyên dương, giới hạn từ 1 đến 100%. Giá trị quy đổi không được vượt số tiền cần chi để tích đủ điểm.");
            doGet(request, response);
        }
    }
}
