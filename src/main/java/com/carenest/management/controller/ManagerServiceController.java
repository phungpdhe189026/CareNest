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
                if (cleaned.length() > 100) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=too_long");
                    return;
                }
                if (serviceDAO.categoryExists(cleaned, null)) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=duplicate");
                    return;
                }
                try {
                    serviceDAO.createCategory(cleaned);
                } catch (SQLIntegrityConstraintViolationException ex) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=duplicate");
                    return;
                }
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
                if (cleanedNew.length() > 100) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=too_long");
                    return;
                }
                if (serviceDAO.categoryExists(cleanedNew, oldName)) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=duplicate");
                    return;
                }
                try {
                    int updated = serviceDAO.renameCategory(oldName, cleanedNew);
                    if (updated <= 0) {
                        response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=not_found");
                        return;
                    }
                } catch (SQLIntegrityConstraintViolationException ex) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?catError=duplicate");
                    return;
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
                    serviceDAO.deleteCategory(catName);
                }
                response.sendRedirect(request.getContextPath() + "/manager/catalog?catDeleted=1");
                return;
            }
            if ("delete".equals(action)) {
                int serviceId;
                try {
                    serviceId = Integer.parseInt(request.getParameter("serviceId"));
                } catch (Exception e) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_input");
                    return;
                }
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
            if (serviceName.isEmpty() || serviceName.length() > 150) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=empty_name");
                return;
            }
            String rawServiceType = request.getParameter("serviceType");
            String serviceType = rawServiceType != null ? rawServiceType.trim() : "";
            if (serviceType.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=empty_type");
                return;
            }
            if (serviceType.length() > 100 || !serviceDAO.categoryExists(serviceType, null)) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_type");
                return;
            }
            String rawDescription = request.getParameter("description");
            String description = rawDescription != null ? rawDescription.trim() : "";
            if (description.isEmpty() || description.length() > 2000) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=empty_description");
                return;
            }
            BigDecimal basePrice;
            try {
                basePrice = new BigDecimal(request.getParameter("basePrice").trim());
            } catch (Exception e) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_price");
                return;
            }
            if (basePrice.compareTo(BigDecimal.ZERO) <= 0
                    || basePrice.compareTo(new BigDecimal("99999999.99")) > 0
                    || basePrice.scale() > 2) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_price");
                return;
            }
            double durationHours;
            try {
                durationHours = Double.parseDouble(request.getParameter("durationHours").trim());
            } catch (Exception e) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_duration");
                return;
            }
            if (Double.isNaN(durationHours) || Double.isInfinite(durationHours) || durationHours < 0.25 || durationHours > 24) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_duration");
                return;
            }

            Integer excludeId = null;
            if ("update".equals(action)) {
                try {
                    excludeId = Integer.parseInt(request.getParameter("serviceId"));
                } catch (Exception e) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_input");
                    return;
                }
            }
            if (serviceDAO.existsByName(serviceName, excludeId)) {
                response.sendRedirect(request.getContextPath() + "/manager/catalog?error=duplicate_name");
                return;
            }

            Service s = new Service();
            s.setServiceName(serviceName);
            s.setServiceType(serviceType);
            s.setDescription(description);
            s.setBasePrice(basePrice);
            s.setDurationHours(durationHours);
            s.setTargetConditions(request.getParameter("targetConditions"));
            String feeStr = request.getParameter("lateCancelFeePct");
            int lateCancelFeePct = "update".equals(action) ? 0 : 20;
            if (feeStr != null && !feeStr.isBlank()) {
                try {
                    lateCancelFeePct = Integer.parseInt(feeStr.trim());
                } catch (NumberFormatException e) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_fee");
                    return;
                }
                if (lateCancelFeePct < 0 || lateCancelFeePct > 100) {
                    response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_fee");
                    return;
                }
            }
            s.setLateCancelFeePct(lateCancelFeePct);
            s.setActive(!"false".equals(request.getParameter("isActive")));

            if ("update".equals(action)) {
                s.setServiceId(excludeId);
                serviceDAO.updateService(s);
            } else {
                serviceDAO.createService(s);
            }
            response.sendRedirect(request.getContextPath() + "/manager/catalog?success=1");
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/manager/catalog?error=invalid_input");
        } catch (SQLException e) {
            response.sendRedirect(request.getContextPath() + "/manager/catalog?error=server_error");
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
