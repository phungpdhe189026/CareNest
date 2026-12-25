package com.carenest.management.controller;

import com.carenest.management.service.ManagerLiveShiftService;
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
 * Thin controller for Manager live shift monitoring (online caregivers in active shifts).
 */
@WebServlet(name = "ManagerShiftController", urlPatterns = {"/manager/shifts"})
public class ManagerShiftController extends HttpServlet {

    private final ManagerLiveShiftService liveShiftService = new ManagerLiveShiftService();

    /**
     * Xử lý GET /manager/shifts: nhận bộ lọc & trang, gọi ManagerLiveShiftService lấy KPI + danh sách ca phân trang
     * (kèm badge trễ/treo ca), gắn vào request attribute và forward sang shifts.jsp.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Map<String, Object> model = liveShiftService.loadLiveShiftDashboard(
                    request.getParameter("q"),
                    request.getParameter("status"),
                    request.getParameter("serviceType"),
                    request.getParameter("availability"),
                    request.getParameter("date"),
                    request.getParameter("sort"),
                    request.getParameter("page"));
            model.forEach(request::setAttribute);
        } catch (SQLException e) {
            throw new ServletException("Failed to load live shift monitoring data", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/manager/shifts.jsp").forward(request, response);
    }

    /**
     * Xử lý POST /manager/shifts: đảo trạng thái sẵn sàng nhận ca (toggle_available) của điều dưỡng
     * rồi redirect về /manager/shifts (PRG pattern) và giữ nguyên các tham số lọc đang chọn.
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        try {
            if ("toggle_available".equals(action)) {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                liveShiftService.toggleCaregiverAvailability(caregiverId);
            }
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/manager/shifts?error=invalid_input");
            return;
        } catch (SQLException e) {
            throw new ServletException("Failed to process manager live shift action: " + action, e);
        }

        StringBuilder redirect = new StringBuilder(request.getContextPath()).append("/manager/shifts?toggled=1");
        appendQueryParam(redirect, "q", request.getParameter("q"));
        appendQueryParam(redirect, "status", request.getParameter("status"));
        appendQueryParam(redirect, "serviceType", request.getParameter("serviceType"));
        appendQueryParam(redirect, "availability", request.getParameter("availability"));
        appendQueryParam(redirect, "date", request.getParameter("date"));
        appendQueryParam(redirect, "sort", request.getParameter("sort"));
        response.sendRedirect(redirect.toString());
    }

    /**
     * Nối thêm tham số query đã URL-encode vào URL redirect nếu giá trị không rỗng.
     */
    private void appendQueryParam(StringBuilder sb, String name, String val) {
        if (val != null && !val.isBlank()) {
            sb.append('&').append(name).append('=')
              .append(URLEncoder.encode(val.trim(), StandardCharsets.UTF_8));
        }
    }
}
