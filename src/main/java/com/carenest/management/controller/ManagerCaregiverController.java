package com.carenest.management.controller;

import static com.carenest.management.controller.EmployeeFeedback.CAREGIVER;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.Caregiver;
import com.carenest.common.entity.User;
import com.carenest.common.util.AuthUtil;
import com.carenest.common.util.Pagination;
import com.carenest.management.dao.CaregiverManagementDAO;
import com.carenest.management.service.AccountValidation;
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
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manager controller for creating Caregiver accounts and assigning supported services.
 */
@WebServlet(name = "ManagerCaregiverController", urlPatterns = {"/manager/caregivers"})
@MultipartConfig(maxFileSize = 10 * 1024 * 1024)
public class ManagerCaregiverController extends HttpServlet {

    private final CaregiverManagementDAO caregiverDAO = new CaregiverManagementDAO();
    private final CaregiverViolationService violationService = new CaregiverViolationService();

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
        request.getRequestDispatcher("/manager/accounts").forward(request, response);
    }

    // Return to the same filtered page after a Caregiver action.
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String action = request.getParameter("action");
            if ("toggle_status".equals(action)) {
                int caregiverId;
                try {
                    caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                } catch (Exception e) {
                    CAREGIVER.error(request, "Dữ liệu gửi lên không hợp lệ.");
                    response.sendRedirect(listUrl(request));
                    return;
                }
                String targetStatus = request.getParameter("targetStatus");
                if (!AccountValidation.isValidEmployeeStatus(targetStatus) || caregiverId <= 0) {
                    CAREGIVER.error(request, "Dữ liệu gửi lên không hợp lệ.");
                    response.sendRedirect(listUrl(request));
                    return;
                }
                if ("BLOCKED".equals(targetStatus) && caregiverDAO.hasActiveShift(caregiverId)) {
                    CAREGIVER.error(request, "Không thể khóa Caregiver đang thực hiện ca hoặc chờ báo cáo. Vui lòng xử lý ca trước.");
                    response.sendRedirect(listUrl(request));
                    return;
                }
                caregiverDAO.toggleCaregiverStatus(caregiverId, targetStatus);
                CAREGIVER.success(request, "Cập nhật trạng thái tài khoản Caregiver thành công!");
                response.sendRedirect(listUrl(request));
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
                if (ok) CAREGIVER.success(request, "Đã gỡ vi phạm và cập nhật số lần vi phạm của Caregiver.");
                else CAREGIVER.error(request, "Không thể gỡ vi phạm này.");
                response.sendRedirect(listUrl(request));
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
                if (ok) CAREGIVER.success(request, "Đã gỡ tạm đình chỉ nhận ca cho Caregiver.");
                else CAREGIVER.error(request, "Không thể gỡ tạm đình chỉ nhận ca.");
                response.sendRedirect(listUrl(request));
                return;
            }

            List<Integer> serviceIds = parseServiceIds(request.getParameterValues("serviceIds"));

            if ("update_services".equals(action)) {
                int caregiverId;
                try {
                    caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                } catch (Exception e) {
                    CAREGIVER.error(request, "Dữ liệu gửi lên không hợp lệ.");
                    response.sendRedirect(listUrl(request));
                    return;
                }
                caregiverDAO.updateCaregiverServices(caregiverId, serviceIds);
                CAREGIVER.success(request, "Cập nhật dịch vụ của Caregiver thành công!");
                response.sendRedirect(listUrl(request));
                return;
            }

            if (!"create".equals(action) && !"update".equals(action)) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid action");
                return;
            }

            boolean creating = "create".equals(action);
            User user = new User();
            user.setRole("CAREGIVER");
            if (!creating) {
                int caregiverId = Integer.parseInt(request.getParameter("caregiverId"));
                if (caregiverId <= 0) throw new NumberFormatException();
                user.setUserId(caregiverId);
            }
            user.setFullName(request.getParameter("fullName"));
            user.setPhone(request.getParameter("phone"));
            user.setEmail(request.getParameter("email"));
            try {
                AccountValidation.prepareEmployee(user, request.getParameter("password"), creating);
            } catch (IllegalArgumentException ex) {
                redirectWithFormError(request, response, action, ex.getMessage());
                return;
            }

            String baseAddress = request.getParameter("baseAddress") != null ? request.getParameter("baseAddress").trim() : "";
            String licenseNumber = request.getParameter("licenseNumber") != null ? request.getParameter("licenseNumber").trim() : "";
            if (baseAddress.isEmpty() || baseAddress.length() > 255) {
                redirectWithFormError(request, response, action, "Địa chỉ làm việc phải có từ 1 đến 255 ký tự.");
                return;
            }
            if (licenseNumber.length() > 50) {
                redirectWithFormError(request, response, action, "Số chứng chỉ không được vượt quá 50 ký tự.");
                return;
            }

            Caregiver cg = new Caregiver();
            cg.setGender(request.getParameter("gender"));
            int parsedAge;
            try {
                String ageStr = request.getParameter("age");
                parsedAge = Integer.parseInt(ageStr != null ? ageStr.trim() : "");
            } catch (NumberFormatException e) {
                redirectWithFormError(request, response, action, "Tuổi Caregiver phải từ 18 đến 75.");
                return;
            }
            if (parsedAge < 18 || parsedAge > 75) {
                redirectWithFormError(request, response, action, "Tuổi Caregiver phải từ 18 đến 75.");
                return;
            }
            cg.setAge(parsedAge);
            cg.setBio(request.getParameter("bio"));
            int expYears;
            try {
                String expStr = request.getParameter("experienceYears");
                expYears = Integer.parseInt(expStr != null ? expStr.trim() : "");
            } catch (NumberFormatException e) {
                redirectWithFormError(request, response, action, "Số năm kinh nghiệm phải từ 0 đến số tuổi trừ 18.");
                return;
            }
            if (expYears < 0 || expYears > parsedAge - 18) {
                redirectWithFormError(request, response, action, "Số năm kinh nghiệm phải từ 0 đến số tuổi trừ 18.");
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
                redirectWithFormError(request, response, action, "Chứng chỉ phải là tệp PDF, JPG hoặc PNG hợp lệ.");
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
                    redirectWithFormError(request, response, action, "Ngày hết hạn chứng chỉ không hợp lệ.");
                    return;
                }
                if (d.isBefore(today)) {
                    redirectWithFormError(request, response, action, "Ngày hết hạn chứng chỉ phải từ hôm nay trở đi.");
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
                    redirectWithFormError(request, response, action, "Ngày hết hạn chứng chỉ không hợp lệ.");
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
                redirectWithFormError(request, response, action, "Tọa độ địa chỉ không hợp lệ.");
                return;
            }

            if (certificates.isEmpty()) {
                redirectWithFormError(request, response, action, "Caregiver phải có ít nhất một chứng chỉ hợp lệ.");
                return;
            }

            if (creating) {
                caregiverDAO.createCaregiverAccount(user, cg, serviceIds, certificates);
                CAREGIVER.success(request, "Tạo tài khoản Caregiver thành công!");
            } else {
                caregiverDAO.updateCaregiverAccount(user, cg, serviceIds, user.getPasswordHash() != null, certificates);
                CAREGIVER.success(request, "Cập nhật tài khoản Caregiver thành công!");
            }
            response.sendRedirect(listUrl(request));
        } catch (IllegalStateException ex) {
            CAREGIVER.error(request, "Dung lượng tệp chứng chỉ vượt quá giới hạn 10 MB.");
            response.sendRedirect(request.getContextPath() + "/manager/accounts?tab=caregiver");
        } catch (SQLIntegrityConstraintViolationException ex) {
            redirectWithFormError(request, response, request.getParameter("action"),
                    "Email hoặc số điện thoại đã được tài khoản khác sử dụng.");
        } catch (NumberFormatException e) {
            CAREGIVER.error(request, "Dữ liệu gửi lên không hợp lệ.");
            response.sendRedirect(listUrl(request));
        } catch (SQLException | IllegalArgumentException e) {
            log("Failed to manage Caregiver account", e);
            CAREGIVER.error(request, "Không thể lưu tài khoản Caregiver. Vui lòng thử lại.");
            response.sendRedirect(listUrl(request));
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

    private String listUrl(HttpServletRequest request) {
        StringBuilder url = new StringBuilder(request.getContextPath()).append("/manager/accounts?tab=caregiver");
        for (String key : List.of("q", "status", "contractType", "serviceId")) {
            // Keep the filter separate from the contract type being edited.
            String value = request.getParameter("filter_" + key);
            if (value != null && !value.isBlank()) {
                url.append('&').append(key).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8));
            }
        }
        int page = Pagination.parsePage(request.getParameter("page"));
        if (page > 1) url.append("&page=").append(page);
        return url.toString();
    }

    private void redirectWithFormError(HttpServletRequest request, HttpServletResponse response,
                                       String action, String message) throws IOException {
        // Keep only non-secret text fields and service selections for the next render.
        Map<String, String> entered = new HashMap<>();
        for (String field : List.of("action", "caregiverId", "fullName", "phone", "email", "gender", "age",
                "experienceYears", "licenseNumber", "bio", "baseAddress", "contractType")) {
            String value = request.getParameter(field);
            if (value != null) entered.put(field, value);
        }
        String[] services = request.getParameterValues("serviceIds");
        entered.put("serviceIds", services == null ? "" : String.join(",", services));
        CAREGIVER.formError(request, message, entered);
        response.sendRedirect(listUrl(request) + ("update".equals(action) ? "&mode=edit" : "&mode=create"));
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
