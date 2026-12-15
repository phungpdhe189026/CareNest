package com.carenest.management.controller;

import com.carenest.common.util.AuthUtil;
import com.carenest.management.dto.HealthMonitoringConfigDTO;
import com.carenest.management.service.CaregiverManagementService;
import com.carenest.management.service.CatalogService;
import com.carenest.management.service.SystemRuleService;
import com.carenest.auth.dto.UserSessionDTO;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

@WebServlet(name = "ManagerViewController", urlPatterns = {
    "/manager/reports", "/manager/catalog", "/manager/rules", "/manager/accounts"
})
public class ManagerViewController extends HttpServlet {

    private final CatalogService catalogService = new CatalogService();
    private final CaregiverManagementService caregiverService = new CaregiverManagementService();
    private final SystemRuleService systemRuleService = new SystemRuleService();

    // Nhận GET /manager/catalog & /manager/accounts -> gọi CatalogService / CaregiverManagementService -> forward sang JSP tương ứng
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (AuthUtil.requireRole(request, response, "MANAGER") == null) {
            return;
        }
        String path = request.getServletPath();
        if ("/manager/accounts".equals(path) && "staff".equals(request.getParameter("tab"))) {
            request.getRequestDispatcher("/manager/staff").forward(request, response);
            return;
        }
        if ("/manager/rules".equals(path)) {
            showRules(request, response);
            return;
        }
        try {
            if ("/manager/catalog".equals(path)) {
                @SuppressWarnings("unchecked")
                Set<String> custom = (Set<String>) request.getServletContext().getAttribute("customServiceCategories");
                request.setAttribute("services", catalogService.getAllServices());
                request.setAttribute("categories", catalogService.getMergedCategories(custom));
            } else if ("/manager/accounts".equals(path)) {
                String q = request.getParameter("q");
                String status = request.getParameter("status");
                String contractType = request.getParameter("contractType");
                Integer serviceId = caregiverService.parseServiceId(request.getParameter("serviceId"));
                request.setAttribute("caregiverSearch", q);
                request.setAttribute("caregiverStatusFilter", status);
                request.setAttribute("caregiverContractFilter", contractType);
                request.setAttribute("caregiverServiceFilter", serviceId);
                request.setAttribute("caregivers", caregiverService.searchCaregivers(q, status, contractType, serviceId));
                request.setAttribute("services", caregiverService.getAllActiveServices());
            }
        } catch (SQLException e) {
            throw new ServletException("Failed to load manager view data", e);
        }

        String view = switch (path) {
            case "/manager/reports" -> "/WEB-INF/views/manager/reports.jsp";
            case "/manager/catalog" -> "/WEB-INF/views/manager/catalog.jsp";
            case "/manager/rules" -> "/WEB-INF/views/manager/rules.jsp";
            case "/manager/accounts" -> "/WEB-INF/views/manager/accounts.jsp";
            default -> "/WEB-INF/views/common/dashboard.jsp";
        };
        request.getRequestDispatcher(view).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/manager/rules".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!authorizeManager(request, response)) return;
        String expected = (String) request.getSession(false).getAttribute("uc25CsrfToken");
        String supplied = request.getParameter("csrfToken");
        if (expected == null || !expected.equals(supplied)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String[] fields = {"minHeartRate", "maxHeartRate", "elderlyTimeoutSeconds",
                "familyTimeoutSeconds", "consecutiveAbnormalReports"};
        Map<String, String> entered = new HashMap<>();
        Map<String, String> errors = new HashMap<>();
        int[] values = new int[fields.length];
        for (int i = 0; i < fields.length; i++) {
            String raw = request.getParameter(fields[i]);
            entered.put(fields[i], raw == null ? "" : raw.trim());
            if (raw == null || !raw.trim().matches("[0-9]+")) {
                errors.put(fields[i], "Nhập số nguyên dương.");
                continue;
            }
            try {
                values[i] = Integer.parseInt(raw.trim());
                if (values[i] <= 0) errors.put(fields[i], "Giá trị phải lớn hơn 0.");
            } catch (NumberFormatException ex) {
                errors.put(fields[i], "Giá trị vượt giới hạn số nguyên.");
            }
        }
        if (!errors.containsKey("minHeartRate") && !errors.containsKey("maxHeartRate")
                && values[0] >= values[1]) {
            errors.put("maxHeartRate", "Nhịp tim tối đa phải lớn hơn nhịp tim tối thiểu.");
        }
        if (errors.isEmpty()) {
            try {
                systemRuleService.updateHealthMonitoringConfig(new HealthMonitoringConfigDTO(
                        values[0], values[1], values[2], values[3], values[4]));
                response.sendRedirect(request.getContextPath() + "/manager/rules?saved=1");
                return;
            } catch (SQLException ex) {
                request.setAttribute("configError", "Không thể lưu cấu hình. Vui lòng thử lại.");
            } catch (IllegalStateException ex) {
                request.setAttribute("configError", ex.getMessage());
            }
        }
        request.setAttribute("entered", entered);
        request.setAttribute("errors", errors);
        showRules(request, response);
    }

    private boolean authorizeManager(HttpServletRequest request, HttpServletResponse response) throws IOException {
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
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

    private void showRules(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (request.getSession().getAttribute("uc25CsrfToken") == null) {
            request.getSession().setAttribute("uc25CsrfToken", UUID.randomUUID().toString());
        }
        try {
            request.setAttribute("config", systemRuleService.getHealthMonitoringConfig());
        } catch (SQLException ex) {
            request.setAttribute("configError", "Không thể tải cấu hình từ cơ sở dữ liệu.");
        } catch (IllegalStateException ex) {
            request.setAttribute("configError", ex.getMessage());
        }
        request.getRequestDispatcher("/WEB-INF/views/manager/rules.jsp").forward(request, response);
    }
}
