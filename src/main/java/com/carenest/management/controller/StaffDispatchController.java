package com.carenest.management.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.util.AuthUtil;
import com.carenest.management.service.StaffDispatchService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;

/**
 * Thin controller for Staff manual booking dispatch & emergency caregiver replacement (/staff/dispatch).
 */
@WebServlet(name = "StaffDispatchController", urlPatterns = {"/staff/dispatch"})
public class StaffDispatchController extends HttpServlet {

    private final StaffDispatchService dispatchService = new StaffDispatchService();

    /**
     * Xử lý GET /staff/dispatch:
     * - Nếu ajax=candidates: trả JSON danh sách điều dưỡng rảnh phù hợp để đổ vào modal Gán/Đổi ĐD.
     * - Ngược lại: tải KPI + danh sách đơn điều phối / nhật ký loại trừ (20 dòng/trang) và forward sang staff/dispatch.jsp.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            if ("candidates".equals(request.getParameter("ajax"))) {
                int bookingId;
                try {
                    bookingId = Integer.parseInt(request.getParameter("bookingId"));
                } catch (NumberFormatException e) {
                    response.setContentType("application/json; charset=UTF-8");
                    response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    response.getWriter().write("{\"error\":\"invalid_booking_id\"}");
                    return;
                }
                String json = dispatchService.getCandidatesJson(bookingId);
                response.setContentType("application/json; charset=UTF-8");
                response.getWriter().write(json);
                return;
            }

            Map<String, Object> model = dispatchService.loadDashboard(
                    request.getParameter("tab"),
                    request.getParameter("mode"),
                    request.getParameter("slaFilter"),
                    request.getParameter("date"),
                    request.getParameter("q"),
                    request.getParameter("page"));
            model.forEach(request::setAttribute);
        } catch (SQLException | NumberFormatException e) {
            throw new ServletException("Failed to load staff dispatch dashboard", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/staff/dispatch.jsp").forward(request, response);
    }

    /**
     * Xử lý POST /staff/dispatch (kiểm tra quyền STAFF): rẽ nhánh 6 thao tác điều phối theo tham số action
     * (assign, unassign, cancel_instant, force_close, cancel_overdue, remove_exclusion), tùy chọn ghi nhận vi phạm ĐD
     * rồi redirect về đúng tab hiện tại kèm kết quả (PRG pattern).
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO staff = AuthUtil.requireRole(request, response, "STAFF");
        if (staff == null) {
            return;
        }
        String action = request.getParameter("action");
        String tab = request.getParameter("tab");
        String safeTab = (tab != null && !tab.isBlank()) ? tab.trim() : "UNASSIGNED";
        String baseRedirect = request.getContextPath() + "/staff/dispatch?tab="
                + URLEncoder.encode(safeTab, StandardCharsets.UTF_8);

        boolean recordViolation = "1".equals(request.getParameter("recordViolation"));
        String violationType = request.getParameter("violationType");

        try {
            if ("assign".equals(action)) {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                String reason = request.getParameter("reason");
                String res = dispatchService.assignOrReplaceCaregiver(
                        bookingId, caregiverId, reason, recordViolation, violationType, staff.getUserId());
                if ("OK".equals(res)) {
                    response.sendRedirect(baseRedirect + "&assigned=1" + (recordViolation ? "&violationRecorded=1" : ""));
                } else {
                    response.sendRedirect(baseRedirect + "&error=" + URLEncoder.encode(res, StandardCharsets.UTF_8));
                }
            } else if ("unassign".equals(action)) {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                String reason = request.getParameter("reason");
                boolean excludeCurrent = !"0".equals(request.getParameter("excludeCurrent"));
                String res = dispatchService.unassignBackToMarket(
                        bookingId, reason, excludeCurrent, recordViolation, violationType, staff.getUserId());
                if ("OK".equals(res)) {
                    response.sendRedirect(baseRedirect + "&unassigned=1" + (recordViolation ? "&violationRecorded=1" : ""));
                } else {
                    response.sendRedirect(baseRedirect + "&error=" + URLEncoder.encode(res, StandardCharsets.UTF_8));
                }
            } else if ("cancel_instant".equals(action)) {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                String reason = request.getParameter("reason");
                boolean excludeCurrent = !"0".equals(request.getParameter("excludeCurrent"));
                String res = dispatchService.cancelInstantOrder(bookingId, reason, excludeCurrent);
                if ("OK".equals(res)) {
                    response.sendRedirect(baseRedirect + "&cancelled=1");
                } else {
                    response.sendRedirect(baseRedirect + "&error=" + URLEncoder.encode(res, StandardCharsets.UTF_8));
                }
            } else if ("force_close".equals(action)) {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                String reason = request.getParameter("reason");
                boolean markPaidExternal = "MARK_PAID_AND_COMPLETE".equals(request.getParameter("closeMode"));
                String res = dispatchService.forceCloseOverdueShift(bookingId, reason, markPaidExternal);
                if ("OK".equals(res)) {
                    response.sendRedirect(baseRedirect + "&closed=1");
                } else {
                    response.sendRedirect(baseRedirect + "&error=" + URLEncoder.encode(res, StandardCharsets.UTF_8));
                }
            } else if ("cancel_overdue".equals(action)) {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                String reason = request.getParameter("reason");
                boolean excludeCurrent = !"0".equals(request.getParameter("excludeCurrent"));
                String res = dispatchService.cancelOverdueNoShowOrder(
                        bookingId, reason, excludeCurrent, recordViolation, violationType, staff.getUserId());
                if ("OK".equals(res)) {
                    response.sendRedirect(baseRedirect + "&overdueCancelled=1" + (recordViolation ? "&violationRecorded=1" : ""));
                } else {
                    response.sendRedirect(baseRedirect + "&error=" + URLEncoder.encode(res, StandardCharsets.UTF_8));
                }
            } else if ("remove_exclusion".equals(action)) {
                int bookingId = Integer.parseInt(request.getParameter("bookingId"));
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                boolean ok = dispatchService.removeExclusion(bookingId, caregiverId);
                response.sendRedirect(baseRedirect + "&unlocked=" + (ok ? "1" : "0"));
            } else {
                response.sendRedirect(baseRedirect);
            }
        } catch (NumberFormatException e) {
            response.sendRedirect(baseRedirect + "&error=invalid_input");
        } catch (SQLException e) {
            throw new ServletException("Failed to process staff dispatch action: " + action, e);
        }
    }
}
