package com.carenest.management.controller;

import com.carenest.management.service.ManagerReportService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Thin controller for Manager operational reports, multi-criteria filtering, pagination, and CSV export.
 */
@WebServlet(name = "ManagerReportController", urlPatterns = {"/manager/reports"})
public class ManagerReportController extends HttpServlet {

    private final ManagerReportService reportService = new ManagerReportService();

    /**
     * Xử lý GET /manager/reports:
     * gom 11 tham số lọc từ URL; nếu export=csv thì xuất file CSV tải về trực tiếp;
     * ngược lại gọi ManagerReportService tổng hợp KPI/biểu đồ/bảng, đẩy vào request attribute và forward sang reports.jsp.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<String, String> params = new HashMap<>();
        params.put("preset", request.getParameter("preset"));
        params.put("fromDate", request.getParameter("fromDate"));
        params.put("toDate", request.getParameter("toDate"));
        params.put("district", request.getParameter("district"));
        params.put("serviceType", request.getParameter("serviceType"));
        params.put("shiftFilter", request.getParameter("shiftFilter"));
        params.put("caregiverId", request.getParameter("caregiverId"));
        params.put("q", request.getParameter("q"));
        params.put("sortBy", request.getParameter("sortBy"));
        params.put("page", request.getParameter("page"));
        params.put("pageSize", request.getParameter("pageSize"));

        try {
            if ("csv".equalsIgnoreCase(request.getParameter("export"))) {
                String csv = reportService.buildSettlementCsv(params);
                response.setContentType("text/csv; charset=UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"carenest-operational-report.csv\"");
                response.getWriter().write(csv);
                return;
            }

            Map<String, Object> model = reportService.loadReportDashboard(params);
            model.forEach(request::setAttribute);
        } catch (SQLException e) {
            throw new ServletException("Failed to load manager report dashboard", e);
        }

        request.getRequestDispatcher("/WEB-INF/views/manager/reports.jsp").forward(request, response);
    }
}
