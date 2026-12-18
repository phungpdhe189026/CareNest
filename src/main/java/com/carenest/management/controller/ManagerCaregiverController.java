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
        try {
            String action = request.getParameter("action");
            if ("delete".equals(action)) {
                int caregiverId;
                try {
                    caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                } catch (NumberFormatException e) {
                    response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=invalid_input");
                    return;
                }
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
                int caregiverId;
                try {
                    caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                } catch (Exception e) {
                    response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=invalid_input");
                    return;
                }
                String targetStatus = request.getParameter("targetStatus");
                String normalized = "BLOCKED".equalsIgnoreCase(targetStatus) ? "BLOCKED" : "ACTIVE";
                if ("BLOCKED".equals(normalized) && caregiverDAO.hasActiveShift(caregiverId)) {
                    response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=active_shift_in_progress");
                    return;
                }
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
                int caregiverId;
                try {
                    caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                } catch (Exception e) {
                    response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=invalid_input");
                    return;
                }
                caregiverDAO.updateCaregiverServices(caregiverId, serviceIds);
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&updated=1");
                return;
            }

            String fullName = request.getParameter("fullName") != null ? request.getParameter("fullName").trim() : "";
            String phone = request.getParameter("phone") != null ? request.getParameter("phone").trim() : "";
            String email = request.getParameter("email") != null ? request.getParameter("email").trim() : "";
            String baseAddress = request.getParameter("baseAddress") != null ? request.getParameter("baseAddress").trim() : "";
            String licenseNumber = request.getParameter("licenseNumber") != null ? request.getParameter("licenseNumber").trim() : "";
            String rawPassword = request.getParameter("password");
            boolean hasPassword = rawPassword != null && !rawPassword.isBlank();

            if (fullName.isEmpty() || fullName.length() > 100) {
                redirectWithFormError(request, response, action, "empty_fullname");
                return;
            }
            if (!phone.matches("^0\\d{9}$")) {
                redirectWithFormError(request, response, action, "invalid_phone");
                return;
            }
            if (email.isEmpty() || email.length() > 100 || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                redirectWithFormError(request, response, action, "invalid_email");
                return;
            }
            if ((!"update".equals(action) && !hasPassword) || (hasPassword && rawPassword.length() < 6)) {
                redirectWithFormError(request, response, action, "short_password");
                return;
            }
            if (baseAddress.isEmpty() || baseAddress.length() > 255) {
                redirectWithFormError(request, response, action, "empty_address");
                return;
            }
            if (licenseNumber.length() > 50) {
                redirectWithFormError(request, response, action, "invalid_license_number");
                return;
            }

            User user = new User();
            user.setFullName(fullName);
            user.setPhone(phone);
            user.setEmail(email);
            if (hasPassword) {
                user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
            }

            Caregiver cg = new Caregiver();
            cg.setGender(request.getParameter("gender"));
            int parsedAge;
            try {
                String ageStr = request.getParameter("age");
                parsedAge = Integer.parseInt(ageStr != null ? ageStr.trim() : "");
            } catch (NumberFormatException e) {
                redirectWithFormError(request, response, action, "invalid_age");
                return;
            }
            if (parsedAge < 18 || parsedAge > 75) {
                redirectWithFormError(request, response, action, "invalid_age");
                return;
            }
            cg.setAge(parsedAge);
            cg.setBio(request.getParameter("bio"));
            int expYears;
            try {
                String expStr = request.getParameter("experienceYears");
                expYears = Integer.parseInt(expStr != null ? expStr.trim() : "");
            } catch (NumberFormatException e) {
                redirectWithFormError(request, response, action, "invalid_experience");
                return;
            }
            if (expYears < 0 || expYears > parsedAge - 18) {
                redirectWithFormError(request, response, action, "invalid_experience");
                return;
            }
            cg.setExperienceYears(expYears);
            cg.setLicenseNumber(licenseNumber);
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

            String[] newExpiries = request.getParameterValues("licenseExpiryDates");
            try {
                saveCertificateFilesWithExpiries(request, newExpiries, certificates);
            } catch (IllegalArgumentException ex) {
                redirectWithFormError(request, response, action, "invalid_file");
                return;
            }

            List<String> allUrls = new ArrayList<>();
            LocalDate earliestExpiry = null;
            LocalDate today = LocalDate.now();
            for (String[] cert : certificates) {
                allUrls.add(cert[0]);
                LocalDate d;
                try {
                    d = LocalDate.parse(cert[1]);
                } catch (Exception e) {
                    redirectWithFormError(request, response, action, "invalid_expiry");
                    return;
                }
                if (d.isBefore(today)) {
                    redirectWithFormError(request, response, action, "expired_license");
                    return;
                }
                if (earliestExpiry == null || d.isBefore(earliestExpiry)) {
                    earliestExpiry = d;
                }
            }
            cg.setLicenseFileUrl(allUrls.isEmpty() ? null : String.join("|", allUrls));
            String fallbackExpiry = request.getParameter("licenseExpiryDate");
            if (earliestExpiry != null) {
                cg.setLicenseExpiryDate(earliestExpiry);
            } else if (fallbackExpiry != null && !fallbackExpiry.isBlank()) {
                try {
                    cg.setLicenseExpiryDate(LocalDate.parse(fallbackExpiry.trim()));
                } catch (Exception e) {
                    redirectWithFormError(request, response, action, "invalid_expiry");
                    return;
                }
            } else {
                cg.setLicenseExpiryDate(LocalDate.now().plusYears(1));
            }
            cg.setBaseAddress(baseAddress);
            String latStr = request.getParameter("baseLat");
            String lngStr = request.getParameter("baseLng");
            try {
                cg.setBaseLat(latStr != null && !latStr.isBlank() ? Double.parseDouble(latStr.trim()) : 10.762622);
                cg.setBaseLng(lngStr != null && !lngStr.isBlank() ? Double.parseDouble(lngStr.trim()) : 106.660172);
            } catch (NumberFormatException e) {
                redirectWithFormError(request, response, action, "invalid_coordinates");
                return;
            }

            if (certificates.isEmpty()) {
                redirectWithFormError(request, response, action, "missing_cert");
                return;
            }

            if ("update".equals(action)) {
                int caregiverId;
                try {
                    caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                } catch (NumberFormatException e) {
                    redirectWithFormError(request, response, action, "invalid_input");
                    return;
                }
                user.setUserId(caregiverId);
                caregiverDAO.updateCaregiverAccount(user, cg, serviceIds, hasPassword, certificates);
                response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&updated=1");
                return;
            }

            caregiverDAO.createCaregiverAccount(user, cg, serviceIds, certificates);
            response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&created=1");
        } catch (IllegalStateException ex) {
            response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=file_too_large");
        } catch (SQLIntegrityConstraintViolationException ex) {
            String msg = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
            String errCode = msg.contains("phone") ? "duplicate_phone"
                    : (msg.contains("email") ? "duplicate_email" : "duplicate");
            redirectWithFormError(request, response, request.getParameter("action"), errCode);
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=invalid_input");
        } catch (SQLException | IllegalArgumentException e) {
            response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver&error=server_error");
        }
    }

    private List<Integer> parseServiceIds(String[] rawIds) {
        List<Integer> ids = new ArrayList<>();
        if (rawIds != null) {
            for (String s : rawIds) {
                if (s != null && !s.isBlank()) {
                    try {
                        ids.add(Integer.parseInt(s.trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return ids;
    }

    private void redirectWithFormError(HttpServletRequest request, HttpServletResponse response,
                                       String action, String errorCode) throws IOException {
        saveFormFlash(request);
        String modeParam = "update".equals(action)
                ? "&mode=edit&editId=" + (request.getParameter("caregiverId") != null ? request.getParameter("caregiverId") : "")
                : "&mode=create";
        response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver" + modeParam + "&error=" + errorCode);
    }

    private void saveFormFlash(HttpServletRequest request) {
        java.util.Map<String, String> flash = new java.util.HashMap<>();
        flash.put("action", request.getParameter("action"));
        flash.put("caregiverId", request.getParameter("caregiverId"));
        flash.put("fullName", request.getParameter("fullName"));
        flash.put("phone", request.getParameter("phone"));
        flash.put("email", request.getParameter("email"));
        flash.put("gender", request.getParameter("gender"));
        flash.put("age", request.getParameter("age"));
        flash.put("experienceYears", request.getParameter("experienceYears"));
        flash.put("licenseNumber", request.getParameter("licenseNumber"));
        flash.put("bio", request.getParameter("bio"));
        flash.put("baseAddress", request.getParameter("baseAddress"));
        flash.put("contractType", request.getParameter("contractType"));
        request.getSession().setAttribute("caregiverFormFlash", flash);
    }

    private void saveCertificateFilesWithExpiries(HttpServletRequest request, String[] newExpiries,
                                                  List<String[]> certificates) throws IOException, ServletException {
        String uploadDir = request.getServletContext().getRealPath("/uploads/certificates");
        if (uploadDir == null) {
            return;
        }
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        int fileInputIndex = 0;
        int savedCount = 0;
        for (Part filePart : request.getParts()) {
            String fieldName = filePart.getName();
            if (!"licenseFiles".equals(fieldName) && !"licenseFile".equals(fieldName)) {
                continue;
            }
            int currentIdx = fileInputIndex++;
            if (filePart.getSize() <= 0) {
                continue;
            }
            String submitted = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
            String lower = submitted.toLowerCase();
            if (!(lower.endsWith(".pdf") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png"))) {
                throw new IllegalArgumentException("invalid_file");
            }
            byte[] header = new byte[4];
            try (java.io.InputStream is = filePart.getInputStream()) {
                int read = is.read(header);
                if (read < 4) {
                    throw new IllegalArgumentException("invalid_file");
                }
                boolean isPdf = header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46; // %PDF
                boolean isJpg = (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                boolean isPng = (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47;
                if (!isPdf && !isJpg && !isPng) {
                    throw new IllegalArgumentException("invalid_file");
                }
            }
            String safeName = System.currentTimeMillis() + "_" + (savedCount++) + "_" + submitted.replaceAll("[^a-zA-Z0-9._-]", "_");
            filePart.write(uploadDir + File.separator + safeName);
            String exp = (newExpiries != null && currentIdx < newExpiries.length
                    && newExpiries[currentIdx] != null && !newExpiries[currentIdx].isBlank())
                    ? newExpiries[currentIdx].trim()
                    : LocalDate.now().plusYears(1).toString();
            certificates.add(new String[]{"/uploads/certificates/" + safeName, exp});
        }
    }
}
