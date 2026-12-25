package com.carenest.management.controller;

import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.Pagination;
import com.carenest.management.service.AccountValidation;
import com.carenest.management.service.CaregiverManagementService;
import com.carenest.management.service.CatalogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;

@WebServlet(name = "ManagerViewController", urlPatterns = {
    "/manager/catalog", "/manager/accounts"
})
public class ManagerViewController extends HttpServlet {

    private final CatalogService catalogService = new CatalogService();
    private final CaregiverManagementService caregiverService = new CaregiverManagementService();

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
        try {
            if ("/manager/catalog".equals(path)) {
                @SuppressWarnings("unchecked")
                Set<String> custom = (Set<String>) request.getServletContext().getAttribute("customServiceCategories");
                request.setAttribute("services", catalogService.getAllServices());
                request.setAttribute("categories", catalogService.getMergedCategories(custom));
            } else if ("/manager/accounts".equals(path)) {
                String q = request.getParameter("q");
                String status = request.getParameter("status");
                if (!AccountValidation.isValidEmployeeStatus(status)) status = "";
                String contractType = request.getParameter("contractType");
                if (!"LABOR_CONTRACT".equals(contractType) && !"COLLABORATOR_CONTRACT".equals(contractType)) {
                    contractType = "";
                }
                Integer serviceId = caregiverService.parseServiceId(request.getParameter("serviceId"));
                request.setAttribute("caregiverSearch", q);
                request.setAttribute("caregiverStatusFilter", status);
                request.setAttribute("caregiverContractFilter", contractType);
                request.setAttribute("caregiverServiceFilter", serviceId);
                request.setAttribute("activeTab", "caregiver");
                EmployeeFeedback.CAREGIVER.expose(request);
                var result = caregiverService.searchCaregivers(q, status, contractType, serviceId,
                        Pagination.parsePage(request.getParameter("page")));
                request.setAttribute("caregiverCounts", result.counts());
                request.setAttribute("pagination", result.pagination());
                request.setAttribute("caregivers", result.rows());
                request.setAttribute("services", caregiverService.getAllActiveServices());
            }
        } catch (SQLException e) {
            throw new ServletException("Failed to load manager view data", e);
        }

        String view = switch (path) {
            case "/manager/catalog" -> "/WEB-INF/views/manager/catalog.jsp";
            case "/manager/accounts" -> "/WEB-INF/views/manager/accounts.jsp";
            default -> "/WEB-INF/views/common/dashboard.jsp";
        };
        request.getRequestDispatcher(view).forward(request, response);
    }
}
