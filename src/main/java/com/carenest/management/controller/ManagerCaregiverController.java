package com.carenest.management.controller;

import com.carenest.common.entity.Caregiver;
import com.carenest.common.entity.User;
import com.carenest.common.util.PasswordUtil;
import com.carenest.management.dao.CaregiverManagementDAO;
import com.carenest.management.dao.ServiceDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Manager controller for creating Caregiver accounts and assigning supported services.
 */
@WebServlet(name = "ManagerCaregiverController", urlPatterns = {"/manager/caregivers"})
@MultipartConfig(maxFileSize = 10 * 1024 * 1024)
public class ManagerCaregiverController extends HttpServlet {

    private final CaregiverManagementDAO caregiverDAO = new CaregiverManagementDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("staff".equals(request.getParameter("tab"))) {
            request.getRequestDispatcher("/manager/staff").forward(request, response);
            return;
        }
        try {
            request.setAttribute("caregivers", caregiverDAO.getAllCaregiversSummary());
            request.setAttribute("services", serviceDAO.getAllActiveServices());
            request.getRequestDispatcher("/WEB-INF/views/manager/accounts.jsp").forward(request, response);
        } catch (SQLException e) {
            throw new ServletException("Failed to load caregivers", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        try {
            if ("delete".equals(action)) {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                try {
                    caregiverDAO.deleteCaregiverAccount(caregiverId);
                    response.sendRedirect(request.getContextPath() + "/manager/caregivers?deleted=1");
                } catch (SQLIntegrityConstraintViolationException ex) {
                    response.sendRedirect(request.getContextPath() + "/manager/caregivers?deleteError=in_use");
                }
                return;
            }

            if ("toggle_status".equals(action)) {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                String targetStatus = request.getParameter("targetStatus");
                String normalized = "BLOCKED".equalsIgnoreCase(targetStatus) ? "BLOCKED" : "ACTIVE";
                caregiverDAO.toggleCaregiverStatus(caregiverId, normalized);
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&statusUpdated=1");
                return;
            }

            List<Integer> serviceIds = parseServiceIds(request.getParameterValues("serviceIds"));

            if ("update_services".equals(action)) {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                caregiverDAO.updateCaregiverServices(caregiverId, serviceIds);
                response.sendRedirect(request.getContextPath() + "/manager/caregivers?updated=1");
                return;
            }

            User user = new User();
            user.setFullName(request.getParameter("fullName"));
            user.setPhone(request.getParameter("phone"));
            user.setEmail(request.getParameter("email"));
            String rawPassword = request.getParameter("password");
            boolean hasPassword = rawPassword != null && !rawPassword.isBlank();
            if (hasPassword) {
                user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
            }

            Caregiver cg = new Caregiver();
            cg.setGender(request.getParameter("gender"));
            String ageStr = request.getParameter("age");
            if (ageStr != null && !ageStr.isBlank()) {
                cg.setAge(Integer.parseInt(ageStr));
            }
            cg.setBio(request.getParameter("bio"));
            cg.setExperienceYears(Integer.parseInt(request.getParameter("experienceYears")));
            cg.setLicenseNumber(request.getParameter("licenseNumber"));
            String uploadedUrl = saveCertificateFile(request);
            if ("update".equals(action)) {
                List<String> combined = new ArrayList<>();
                String[] kept = request.getParameterValues("keptLicenseFiles");
                if (kept != null) {
                    for (String k : kept) {
                        if (k != null && !k.isBlank()) {
                            combined.add(k.trim());
                        }
                    }
                }
                if (uploadedUrl != null && !uploadedUrl.isBlank()) {
                    for (String u : uploadedUrl.split("\\|")) {
                        if (!u.isBlank()) {
                            combined.add(u.trim());
                        }
                    }
                }
                cg.setLicenseFileUrl(String.join("|", combined));
            } else if (uploadedUrl != null) {
                cg.setLicenseFileUrl(uploadedUrl);
            }
            cg.setLicenseExpiryDate(LocalDate.parse(request.getParameter("licenseExpiryDate")));
            cg.setBaseAddress(request.getParameter("baseAddress"));
            String latStr = request.getParameter("baseLat");
            String lngStr = request.getParameter("baseLng");
            cg.setBaseLat(latStr != null && !latStr.isBlank() ? Double.parseDouble(latStr) : 10.762622);
            cg.setBaseLng(lngStr != null && !lngStr.isBlank() ? Double.parseDouble(lngStr) : 106.660172);

            if ("update".equals(action)) {
                user.setUserId(Integer.parseInt(request.getParameter("caregiverId")));
                caregiverDAO.updateCaregiverAccount(user, cg, serviceIds, hasPassword);
                response.sendRedirect(request.getContextPath() + "/manager/caregivers?updated=1");
                return;
            }

            caregiverDAO.createCaregiverAccount(user, cg, serviceIds);
            response.sendRedirect(request.getContextPath() + "/manager/caregivers?created=1");
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Failed to manage caregiver account", e);
        }
    }

    private List<Integer> parseServiceIds(String[] rawIds) {
        List<Integer> ids = new ArrayList<>();
        if (rawIds != null) {
            for (String s : rawIds) {
                if (s != null && !s.isBlank()) {
                    ids.add(Integer.parseInt(s.trim()));
                }
            }
        }
        return ids;
    }

    private String saveCertificateFile(HttpServletRequest request) throws IOException, ServletException {
        String uploadDir = request.getServletContext().getRealPath("/uploads/certificates");
        if (uploadDir == null) {
            return null;
        }
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        List<String> savedUrls = new ArrayList<>();
        for (Part filePart : request.getParts()) {
            String fieldName = filePart.getName();
            if ((!"licenseFiles".equals(fieldName) && !"licenseFile".equals(fieldName)) || filePart.getSize() <= 0) {
                continue;
            }
            String submitted = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
            String safeName = System.currentTimeMillis() + "_" + savedUrls.size() + "_" + submitted.replaceAll("[^a-zA-Z0-9._-]", "_");
            filePart.write(uploadDir + File.separator + safeName);
            savedUrls.add("/uploads/certificates/" + safeName);
        }
        return savedUrls.isEmpty() ? null : String.join("|", savedUrls);
    }
}
