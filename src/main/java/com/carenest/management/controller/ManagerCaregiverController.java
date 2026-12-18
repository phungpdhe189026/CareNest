package com.carenest.management.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.Caregiver;
import com.carenest.common.entity.User;
import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.PasswordUtil;
import com.carenest.management.dao.CaregiverManagementDAO;
import com.carenest.management.dao.ServiceDAO;
import com.carenest.management.service.CaregiverViolationService;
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
    private final CaregiverViolationService violationService = new CaregiverViolationService();

    // Nhận GET /manager/caregivers -> gọi caregiverDAO.getAllCaregiversSummary() & serviceDAO.getAllActiveServices() -> forward sang accounts.jsp
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("violations".equals(request.getParameter("ajax"))) {
            if (AuthUtil.requireRole(request, response, "MANAGER") == null) {
                return;
            }
            try {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                response.setContentType("application/json; charset=UTF-8");
                response.getWriter().write(violationService.getViolationsJson(caregiverId));
                return;
            } catch (SQLException | NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid caregiverId");
                return;
            }
        }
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

    // Nhận POST /manager/caregivers -> gọi caregiverDAO tạo/sửa/xóa Caregiver -> redirect về /manager/caregivers
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        try {
            if ("delete".equals(action)) {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                if (caregiverDAO.hasActiveShifts(caregiverId)) {
                    response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&deleteError=has_active_shifts");
                    return;
                }
                try {
                    caregiverDAO.deleteCaregiverAccount(caregiverId);
                    response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&deleted=1");
                } catch (SQLIntegrityConstraintViolationException ex) {
                    response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&deleteError=in_use");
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

            if ("revoke_violation".equals(action)) {
                UserSessionDTO manager = AuthUtil.requireRole(request, response, "MANAGER");
                if (manager == null) {
                    return;
                }
                int violationId = Integer.parseInt(request.getParameter("violationId"));
                String revokeNote = request.getParameter("revokeNote");
                boolean ok = violationService.revokeViolation(violationId, manager.getUserId(), revokeNote);
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&violationRevoked=" + (ok ? "1" : "0"));
                return;
            }

            if ("lift_suspension".equals(action)) {
                UserSessionDTO manager = AuthUtil.requireRole(request, response, "MANAGER");
                if (manager == null) {
                    return;
                }
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                String note = request.getParameter("note");
                boolean ok = violationService.liftSuspensionEarly(caregiverId, manager.getUserId(), note);
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&suspensionLifted=" + (ok ? "1" : "0"));
                return;
            }

            List<Integer> serviceIds = parseServiceIds(request.getParameterValues("serviceIds"));

            if ("update_services".equals(action)) {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                caregiverDAO.updateCaregiverServices(caregiverId, serviceIds);
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&updated=1");
                return;
            }

            String fullName = request.getParameter("fullName") != null ? request.getParameter("fullName").trim() : "";
            String phone = request.getParameter("phone") != null ? request.getParameter("phone").trim() : "";
            String workAddress = request.getParameter("workAddress") != null ? request.getParameter("workAddress").trim() : "";
            String rawPassword = request.getParameter("password");
            boolean hasPassword = rawPassword != null && !rawPassword.isBlank();

            if (fullName.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=empty_fullname");
                return;
            }
            if (!phone.matches("^0\\d{9}$")) {
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=invalid_phone");
                return;
            }
            if ((!"update".equals(action) && !hasPassword) || (hasPassword && rawPassword.length() < 6)) {
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=short_password");
                return;
            }
            if (workAddress.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=empty_address");
                return;
            }

            User user = new User();
            user.setFullName(fullName);
            user.setPhone(phone);
            user.setEmail(request.getParameter("email"));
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
            String contractType = request.getParameter("contractType");
            cg.setContractType("COLLABORATOR_CONTRACT".equals(contractType) ? "COLLABORATOR_CONTRACT" : "LABOR_CONTRACT");

            List<String[]> certificates = new ArrayList<>();
            if ("update".equals(action)) {
                String[] kept = request.getParameterValues("keptLicenseFiles");
                String[] keptExpiries = request.getParameterValues("keptLicenseExpiryDates");
                if (kept != null) {
                    for (int i = 0; i < kept.length; i++) {
                        if (kept[i] != null && !kept[i].isBlank()) {
                            String exp = (keptExpiries != null && i < keptExpiries.length && keptExpiries[i] != null && !keptExpiries[i].isBlank())
                                    ? keptExpiries[i].trim()
                                    : LocalDate.now().plusYears(1).toString();
                            certificates.add(new String[]{kept[i].trim(), exp});
                        }
                    }
                }
            }

            List<String> newUrls = saveCertificateFiles(request);
            String[] newExpiries = request.getParameterValues("licenseExpiryDates");
            for (int i = 0; i < newUrls.size(); i++) {
                String exp = (newExpiries != null && i < newExpiries.length && newExpiries[i] != null && !newExpiries[i].isBlank())
                        ? newExpiries[i].trim()
                        : LocalDate.now().plusYears(1).toString();
                certificates.add(new String[]{newUrls.get(i), exp});
            }

            List<String> allUrls = new ArrayList<>();
            LocalDate earliestExpiry = null;
            for (String[] cert : certificates) {
                allUrls.add(cert[0]);
                LocalDate d = LocalDate.parse(cert[1]);
                if (earliestExpiry == null || d.isBefore(earliestExpiry)) {
                    earliestExpiry = d;
                }
            }
            cg.setLicenseFileUrl(allUrls.isEmpty() ? null : String.join("|", allUrls));
            String fallbackExpiry = request.getParameter("licenseExpiryDate");
            if (earliestExpiry != null) {
                cg.setLicenseExpiryDate(earliestExpiry);
            } else if (fallbackExpiry != null && !fallbackExpiry.isBlank()) {
                cg.setLicenseExpiryDate(LocalDate.parse(fallbackExpiry));
            } else {
                cg.setLicenseExpiryDate(LocalDate.now().plusYears(1));
            }
            cg.setBaseAddress(request.getParameter("baseAddress"));
            String latStr = request.getParameter("baseLat");
            String lngStr = request.getParameter("baseLng");
            cg.setBaseLat(latStr != null && !latStr.isBlank() ? Double.parseDouble(latStr) : 10.762622);
            cg.setBaseLng(lngStr != null && !lngStr.isBlank() ? Double.parseDouble(lngStr) : 106.660172);

            if (!"update".equals(action) && certificates.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=missing_cert");
                return;
            }

            if ("update".equals(action)) {
                user.setUserId(Integer.parseInt(request.getParameter("caregiverId")));
                caregiverDAO.updateCaregiverAccount(user, cg, serviceIds, hasPassword, certificates);
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&updated=1");
                return;
            }

            caregiverDAO.createCaregiverAccount(user, cg, serviceIds, certificates);
            response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&created=1");
        } catch (SQLIntegrityConstraintViolationException ex) {
            String msg = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
            String errCode = msg.contains("phone") ? "duplicate_phone"
                    : (msg.contains("email") ? "duplicate_email" : "duplicate");
            response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=" + errCode);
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

    private List<String> saveCertificateFiles(HttpServletRequest request) throws IOException, ServletException {
        List<String> savedUrls = new ArrayList<>();
        String uploadDir = request.getServletContext().getRealPath("/uploads/certificates");
        if (uploadDir == null) {
            return savedUrls;
        }
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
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
        return savedUrls;
    }
}
