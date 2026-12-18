package com.carenest.management.controller;

import com.carenest.common.entity.Service;
import com.carenest.management.dao.ServiceDAO;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Manager controller for managing service categories and services (price, duration, description).
 */
@WebServlet(name = "ManagerServiceController", urlPatterns = {"/manager/services"})
public class ManagerServiceController extends HttpServlet {

    private static final String ATTR_CUSTOM_CATEGORIES = "customServiceCategories";
    private final ServiceDAO serviceDAO = new ServiceDAO();

    // Nhận GET /manager/services -> gọi serviceDAO.getAllServices() -> forward sang catalog.jsp
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Set<String> categories = getAvailableCategories(request.getServletContext());
            request.setAttribute("services", serviceDAO.getAllServices());
            request.setAttribute("categories", categories);
            request.getRequestDispatcher("/WEB-INF/views/manager/catalog.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Failed to load services", e);
        }
    }

    // Nhận POST /manager/services -> xử lý CRUD danh mục & dịch vụ qua serviceDAO -> redirect về /manager/services
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        try {
            if ("create_category".equals(action)) {
                String newCategory = request.getParameter("categoryName");
                if (newCategory == null || newCategory.trim().isEmpty()) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=empty");
                    return;
                }
                String cleaned = newCategory.trim().replaceAll("\\s+", " ");
                String cmpNew = cleaned.replace('_', ' ').replaceAll("\\s+", " ");
                Set<String> existing = new LinkedHashSet<>(serviceDAO.getDistinctCategories());
                existing.addAll(getCustomCategories(request.getServletContext()));
                boolean isDuplicate = existing.stream()
                        .anyMatch(c -> c != null && c.trim().replace('_', ' ').replaceAll("\\s+", " ").equalsIgnoreCase(cmpNew));
                if (isDuplicate) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=duplicate");
                    return;
                }
                getCustomCategories(request.getServletContext()).add(cleaned);
                response.sendRedirect(request.getContextPath() + "/manager/catalog?catSuccess=1");
                return;
            }
            if ("rename_category".equals(action)) {
                String oldName = request.getParameter("oldCategoryName");
                String newName = request.getParameter("newCategoryName");
                if (oldName == null || newName == null || newName.trim().isEmpty()) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=empty");
                    return;
                }
                String cleanedNew = newName.trim().replaceAll("\\s+", " ");
                String cmpNew = cleanedNew.replace('_', ' ').replaceAll("\\s+", " ");
                String cmpOld = oldName.trim().replace('_', ' ').replaceAll("\\s+", " ");
                Set<String> existing = new LinkedHashSet<>(serviceDAO.getDistinctCategories());
                existing.addAll(getCustomCategories(request.getServletContext()));
                boolean isDuplicate = existing.stream()
                        .filter(c -> c != null && !c.trim().replace('_', ' ').replaceAll("\\s+", " ").equalsIgnoreCase(cmpOld))
                        .anyMatch(c -> c.trim().replace('_', ' ').replaceAll("\\s+", " ").equalsIgnoreCase(cmpNew));
                if (isDuplicate) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=duplicate");
                    return;
                }
                serviceDAO.renameCategory(oldName, cleanedNew);
                Set<String> custom = getCustomCategories(request.getServletContext());
                if (custom.remove(oldName)) {
                    custom.add(cleanedNew);
                }
                response.sendRedirect(request.getContextPath() + "/manager/catalog?catUpdated=1");
                return;
            }
            if ("delete_category".equals(action)) {
                String catName = request.getParameter("categoryName");
                if (catName != null && !catName.isBlank()) {
                    if (serviceDAO.countServicesByCategory(catName) > 0) {
                        response.sendRedirect(request.getContextPath() + "/manager/catalog?catInUse=1");
                        return;
                    }
                    getCustomCategories(request.getServletContext()).remove(catName);
                }
                response.sendRedirect(request.getContextPath() + "/manager/catalog?catDeleted=1");
                return;
            }
            if ("delete".equals(action)) {
                int serviceId = Integer.parseInt(request.getParameter("serviceId"));
                try {
                    serviceDAO.deleteService(serviceId);
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?deleted=1");
                } catch (SQLIntegrityConstraintViolationException ex) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?deleteError=in_use");
                }
                return;
            }

            String rawServiceName = request.getParameter("serviceName");
            String serviceName = rawServiceName != null ? rawServiceName.trim() : "";
            if (serviceName.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=empty_name");
                return;
            }
            String rawServiceType = request.getParameter("serviceType");
            String serviceType = rawServiceType != null ? rawServiceType.trim() : "";
            if (serviceType.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=empty_type");
                return;
            }
            Service s = new Service();
            s.setServiceName(serviceName);
            s.setServiceType(serviceType);
            s.setDescription(request.getParameter("description"));
            BigDecimal basePrice = new BigDecimal(request.getParameter("basePrice"));
            if (basePrice.compareTo(BigDecimal.ZERO) <= 0) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_price");
                return;
            }
            s.setBasePrice(basePrice);
            s.setDurationHours(Double.parseDouble(request.getParameter("durationHours")));
            s.setTargetConditions(request.getParameter("targetConditions"));
            String feeStr = request.getParameter("lateCancelFeePct");
            s.setLateCancelFeePct(feeStr != null && !feeStr.isBlank() ? Integer.parseInt(feeStr) : 20);
            s.setActive(!"false".equals(request.getParameter("isActive")));

            if ("update".equals(action)) {
                s.setServiceId(Integer.parseInt(request.getParameter("serviceId")));
                serviceDAO.updateService(s);
            } else {
                serviceDAO.createService(s);
            }
            response.sendRedirect(request.getContextPath() + "/manager/catalog?success=1");
        } catch (SQLException | NumberFormatException e) {
            throw new ServletException("Failed to save category/service", e);
        }
    }

    @SuppressWarnings("unchecked")
    private Set<String> getCustomCategories(ServletContext ctx) {
        Set<String> custom = (Set<String>) ctx.getAttribute(ATTR_CUSTOM_CATEGORIES);
        if (custom == null) {
            custom = new LinkedHashSet<>();
            ctx.setAttribute(ATTR_CUSTOM_CATEGORIES, custom);
        }
        return custom;
    }

    private Set<String> getAvailableCategories(ServletContext ctx) throws SQLException {
        Set<String> categories = new LinkedHashSet<>();
        categories.addAll(serviceDAO.getDistinctCategories());
        categories.addAll(getCustomCategories(ctx));
        return categories;
    }
}
