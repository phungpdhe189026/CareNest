package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.dto.HealthExaminationDTO;
import com.carenest.health.dto.HealthProfileDTO;
import com.carenest.health.service.MedicationReminderService;
import com.carenest.health.service.HealthProfileService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Bộ điều khiển theo mô hình MVC cho các luồng hồ sơ sức khỏe.
 *
 * <p>{@code /customer/health} phục vụ người cao tuổi xem/tạo/sửa hồ sơ của mình;
 * {@code /family/recipients} phục vụ người thân quản lý hồ sơ người phụ thuộc;
 * {@code /caregiver/health-profile} chỉ đọc hồ sơ của khách hàng thuộc ca được
 * phân công. Bộ điều khiển chọn JSP theo đường dẫn và không trả đối tượng database trực tiếp cho View.</p>
 *
 * <p>Khi nhận form, Controller dựng {@link HealthProfileDTO} cùng phần khám sức
 * khỏe, xử lý tệp PDF nếu có rồi gọi {@link HealthProfileService} để kiểm tra
 * dữ liệu, quyền sở hữu và lưu hồ sơ. PDF đã lưu có thể được tải qua action riêng;
 * quyền tải cũng phải qua Service theo tài khoản hiện tại.</p>
 *
 * <p>Bộ điều khiển chịu trách nhiệm nhận/trả yêu cầu HTTP và điều hướng. Quy tắc hồ sơ ở Service,
 * truy vấn cơ sở dữ liệu ở DAO, còn JSP chỉ hiển thị DTO và thu thập dữ liệu biểu mẫu.</p>
 */
@WebServlet(name = "HealthProfileController", urlPatterns = {
    "/customer/health", "/caregiver/health-profile", "/family/recipients"
})
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 7L * 1024 * 1024)
public class HealthProfileController extends HttpServlet {

    // JSP hiển thị danh sách hồ sơ và form thêm/sửa.
    private static final String VIEW = "/WEB-INF/views/customer/health.jsp";
    private static final long MAX_PDF_BYTES = 5L * 1024 * 1024;

    // Tầng nghiệp vụ xác thực dữ liệu/quyền và gọi lớp truy cập cơ sở dữ liệu.
    private final HealthProfileService profileService = new HealthProfileService();
    private final MedicationReminderService medicationReminderService = new MedicationReminderService();

    // GET /customer/health: tải danh sách, hoặc mở form theo action=new/edit.
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Phân luồng theo route trước: điều dưỡng chỉ xem hồ sơ gắn với ca, FAMILY quản lý hồ sơ phụ thuộc.
        if ("/caregiver/health-profile".equals(request.getServletPath())) {
            showAssignedCaregiverProfile(request, response);
            return;
        }
        // Route FAMILY dùng logic sở hữu riêng, không đi tiếp vào luồng hồ sơ cá nhân của ELDERLY.
        if ("/family/recipients".equals(request.getServletPath())) {
            // Trang người phụ thuộc có JSP và quyền truy cập riêng của FAMILY.
            showFamilyRecipients(request, response);
            return;
        }
        // Danh tính luôn lấy từ session; không tin userId/role do trình duyệt truyền trong URL.
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;

        // Tệp sức khỏe được tải qua nhánh riêng để Service kiểm tra quyền sở hữu trước khi trả nội dung.
        if ("downloadPdf".equals(request.getParameter("action"))) {
            downloadHealthPdf(request, response, user);
            return;
        }

        try {
            // Lấy hồ sơ đúng chủ sở hữu; Service trả về DTO để JSP không dùng entity database.
            // Service nạp danh sách đã giới hạn theo người đăng nhập và chuyển entity thành DTO cho JSP.
            List<HealthProfileDTO> profiles = profileService.findProfiles(user.getUserId(), user.getRole());
            request.setAttribute("profiles", profiles);
            request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
            String action = request.getParameter("action");
            if ("new".equals(action)) {
                // Người cao tuổi chỉ có một hồ sơ cá nhân; người nhà có thể thêm hồ sơ phụ thuộc.
                // Kiểm tra quy tắc một hồ sơ cá nhân cho ELDERLY trước khi mở form trống.
                if (!profileService.canCreateProfile(user.getUserId(), user.getRole())) {
                    response.sendRedirect(request.getContextPath() + "/customer/health?error=alreadyExists");
                    return;
                }
                request.setAttribute("profile", new HealthProfileDTO());
                request.setAttribute("editing", false);
            } else if ("edit".equals(action)) {
                // Chỉ tải hồ sơ sửa nếu hồ sơ đó thuộc tài khoản hiện tại.
                // ID chỉ định hồ sơ cần sửa; Service phải xác minh đồng thời ID và chủ sở hữu.
                HealthProfileDTO profile = profileService.findProfile(
                        parseId(request.getParameter("id")), user.getUserId(), user.getRole());
                if (profile == null) {
                    response.sendRedirect(request.getContextPath() + "/customer/health?error=notFound");
                    return;
                }
                request.setAttribute("profile", profile);
                request.setAttribute("editing", true);
            }
            // Chuyển dữ liệu đã chuẩn bị sang JSP để dựng giao diện.
            request.getRequestDispatcher(VIEW).forward(request, response);
        } catch (NumberFormatException e) {
            // ID không phải số hợp lệ thì coi như không có hồ sơ tương ứng.
            response.sendRedirect(request.getContextPath() + "/customer/health?error=notFound");
        } catch (SQLException | IllegalArgumentException e) {
            // Không nuốt lỗi database hay lỗi role; bọc lại để Tomcat ghi nguyên nhân vào log.
            throw new ServletException("Unable to load health profiles", e);
        }
    }

    // POST /customer/health: nhận form rồi yêu cầu Service kiểm tra và lưu.
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // POST ở URL người phụ thuộc chuyển sang nhánh riêng để mọi thao tác gắn với chủ tài khoản FAMILY.
        if ("/family/recipients".equals(request.getServletPath())) {
            // POST ở route này tạo/sửa/xóa hồ sơ phụ thuộc, không phải hồ sơ cá nhân ELDERLY.
            saveFamilyRecipient(request, response);
            return;
        }
        // Chỉ nhận POST từ tài khoản đã đăng nhập; quyền cụ thể còn được kiểm tra ở Service.
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        // Cài encoding trước khi đọc parameter và tệp multipart để giữ đúng nội dung tiếng Việt.
        request.setCharacterEncoding("UTF-8");
        boolean editing = false;
        HealthProfileDTO profile = null;
        try {
            // Có recipientId nghĩa là sửa; không có nghĩa là tạo hồ sơ mới.
            // Form có recipientId là cập nhật; không có ID là tạo mới. Service vẫn kiểm tra quyền sở hữu.
            editing = request.getParameter("recipientId") != null
                    && !request.getParameter("recipientId").isBlank();
            // Gom các trường form vào DTO trước khi gọi Service.
            // Gom các input thành DTO trước khi xử lý nghiệp vụ, giúp Controller không lưu từng trường riêng lẻ.
            profile = readProfile(request, editing);
            // healthPdf là phần multipart tùy chọn; bỏ qua nếu người dùng chỉ sửa nội dung hồ sơ.
            Part pdfPart = request.getPart("healthPdf");
            if (pdfPart != null && pdfPart.getSize() > 0) {
                if (pdfPart.getSize() > MAX_PDF_BYTES) {
                    forwardFormError(request, response, user, profile, editing,
                            "Phiếu khám phải là tệp PDF hợp lệ, tối đa 5 MB.");
                    return;
                }
                byte[] pdfBytes;
                try (var input = pdfPart.getInputStream()) {
                    pdfBytes = input.readAllBytes();
                }
                // Không chỉ dựa vào đuôi .pdf/MIME do client gửi; kiểm tra byte đầu để xác nhận chữ ký PDF.
                if (pdfBytes.length < 5 || pdfBytes.length > MAX_PDF_BYTES
                        || pdfBytes[0] != '%' || pdfBytes[1] != 'P' || pdfBytes[2] != 'D'
                        || pdfBytes[3] != 'F' || pdfBytes[4] != '-') {
                    forwardFormError(request, response, user, profile, editing,
                            "Phiếu khám phải là tệp PDF hợp lệ, tối đa 5 MB.");
                    return;
                }
                profile.setHealthPdf(pdfBytes);
                String submittedName = pdfPart.getSubmittedFileName();
                String safeName = submittedName == null ? "phieu-kham.pdf" : submittedName.replace('\\', '/');
                safeName = safeName.substring(safeName.lastIndexOf('/') + 1)
                        .replaceAll("[\\r\\n\\\"/]+", "_");
                profile.setHealthPdfFileName(safeName.length() > 255
                        ? safeName.substring(safeName.length() - 255) : safeName);
            }
            // Service xác thực dữ liệu và quyền, sau đó DAO mới được gọi để ghi hồ sơ vào database.
            String error = profileService.save(profile, user.getUserId(), user.getRole(), editing);
            if (error != null) {
                forwardFormError(request, response, user, profile, editing, error);
                return;
            }
            // Nếu hồ sơ có thuốc, tự đồng bộ thuốc và giờ ghi rõ trên phiếu sang UC nhắc thuốc.
            // Đồng bộ lịch thuốc là bước phụ sau khi lưu hồ sơ; lỗi bước này không hoàn tác hồ sơ đã ghi.
            HealthExaminationDTO examination = profile.getExamination();
            if (examination != null && examination.getCurrentMedications() != null
                    && !examination.getCurrentMedications().isBlank()) {
                try {
                    // Service chỉ tạo reminder khi tên thuốc, liều dùng và giờ cụ thể đủ điều kiện.
                    int synced = medicationReminderService.syncFromHealthProfile(profile.getRecipientId(),
                            user.getUserId(), user.getRole(), examination.getCurrentMedications(),
                            examination.getMedicationDosage(), examination.getMedicationTiming());
                    if (synced > 0) {
                        response.sendRedirect(request.getContextPath() + "/customer/health?saved=1&medicationImport=synced");
                        return;
                    }
                    if (synced == 0) {
                        getServletContext().log("Medication import found no writable reminder for recipientId="
                                + profile.getRecipientId() + ", role=" + user.getRole());
                    }
                    // Chuyển mã kết quả nghiệp vụ thành query param để JSP hiển thị thông báo tương ứng.
                    String result = switch (synced) {
                        case -1 -> "noClockTime";
                        case -2 -> "missingDosage";
                        case -3 -> "medicationTooLong";
                        case -4, 0 -> "recipientUnavailable";
                        default -> "failed";
                    };
                    response.sendRedirect(request.getContextPath() + "/customer/health?saved=1&medicationImport=" + result);
                    return;
                } catch (SQLException syncError) {
                    getServletContext().log("Health profile saved, but medication reminders could not be synchronized.", syncError);
                    response.sendRedirect(request.getContextPath() + "/customer/health?saved=1&medicationImport=failed");
                    return;
                }
            }
            // Dùng redirect sau khi lưu để tránh gửi lại form khi người dùng refresh.
            response.sendRedirect(request.getContextPath() + "/customer/health?saved=1");
        } catch (IllegalStateException tooLarge) {
            // MultipartConfig có thể từ chối request quá lớn trước khi phần đọc tệp chạy xong.
            response.sendRedirect(request.getContextPath() + "/customer/health?error=pdfTooLarge");
        } catch (DateTimeParseException | NumberFormatException e) {
            // Dữ liệu ngày/số/ID sai định dạng không được gửi xuống DAO.
            response.sendRedirect(request.getContextPath() + "/customer/health?error=invalidData");
        } catch (SQLException | IllegalArgumentException e) {
            // Các lỗi còn lại cần giữ stack trace để phân biệt lỗi nghiệp vụ và lỗi database.
            throw new ServletException("Unable to save health profile", e);
        }
    }

    // Dựng lại màn hình sau lỗi để người dùng thấy thông báo và các giá trị vừa nhập, không phải nhập lại từ đầu.
    private void forwardFormError(HttpServletRequest request, HttpServletResponse response,
                                  UserSessionDTO user, HealthProfileDTO profile,
                                  boolean editing, String error)
            throws SQLException, ServletException, IOException {
        // Nạp lại danh sách cần cho trang; giữ DTO đang nhập riêng để dữ liệu chưa lưu không bị mất.
        request.setAttribute("profiles", profileService.findProfiles(user.getUserId(), user.getRole()));
        request.setAttribute("profile", profile);
        request.setAttribute("editing", editing);
        request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
        request.setAttribute("formError", error);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    // Luồng xem toàn bộ hồ sơ ở chế độ chỉ đọc cho điều dưỡng được phân công ca.
    // Tải trang chỉ đọc bệnh án cho điều dưỡng; quyền được ràng buộc với chính ca đang được phân công.
    private void showAssignedCaregiverProfile(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Dùng session hiện có để lấy định danh điều dưỡng; không nhận caregiverId từ tham số trình duyệt.
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!"CAREGIVER".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            // bookingId xác định ca; Service/DAO kiểm tra ca thuộc điều dưỡng và còn trong thời gian được xem.
            int bookingId = parseId(request.getParameter("bookingId"));
            HealthProfileDTO profile = profileService.findForAssignedCaregiver(
                    bookingId, user.getUserId(), user.getRole());
            // Không có profile có thể là ca không hợp lệ hoặc loại hợp đồng không được cấp quyền xem.
            if (profile == null) {
<<<<<<< Updated upstream
=======
                String contractType = profileService.findAssignedCaregiverContractType(
                        bookingId, user.getUserId(), user.getRole());
                // Có ca hợp lệ nhưng hợp đồng không phải hợp đồng lao động chính thức: trả 403, không trả bệnh án.
                if (contractType != null && !Caregiver.isLaborContract(contractType)) {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    request.setAttribute("accessDenied", true);
                    request.setAttribute("bookingId", bookingId);
                    request.setAttribute("contractType", contractType);
                    request.getRequestDispatcher("/WEB-INF/views/caregiver/health-profile.jsp")
                            .forward(request, response);
                    return;
                }
>>>>>>> Stashed changes
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            // Chỉ đưa DTO bệnh án sang JSP đọc; route này không có form sửa hay nút lưu.
            request.setAttribute("profile", profile);
            request.setAttribute("bookingId", bookingId);
request.getRequestDispatcher("/WEB-INF/views/caregiver/health-profile.jsp").forward(request, response);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException e) {
            throw new ServletException("Unable to load assigned care health profile", e);
        }
    }

    // Chuẩn bị danh sách và form tạo/sửa hồ sơ phụ thuộc do người thân quản lý.
    private void showFamilyRecipients(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Không tin role gửi từ form; đọc role từ session đăng nhập.
        UserSessionDTO user = sessionUser(request, response);
        if (user == null) return;
        if (!"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            // Danh sách chỉ chứa hồ sơ phụ thuộc thuộc tài khoản FAMILY trong session.
            request.setAttribute("recipientProfiles", profileService.findFamilyDependents(
                    user.getUserId(), user.getRole()));
            // action=new chỉ dựng DTO rỗng; chưa có ghi dữ liệu cho tới khi người dùng gửi POST.
            if ("new".equals(request.getParameter("action"))) {
                request.setAttribute("recipientProfile", new HealthProfileDTO());
            } else if ("edit".equals(request.getParameter("action"))) {
                // Service tìm theo cả recipientId lẫn familyUserId để ngăn sửa hồ sơ của tài khoản khác.
                HealthProfileDTO profile = profileService.findFamilyDependent(parseId(request.getParameter("id")),
                        user.getUserId(), user.getRole());
                if (profile == null) {
                    response.sendRedirect(request.getContextPath() + "/family/recipients?result=notFound");
                    return;
                }
                request.setAttribute("recipientProfile", profile);
            }
            request.getRequestDispatcher("/WEB-INF/views/family/recipients.jsp").forward(request, response);
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=notFound");
        } catch (SQLException e) {
            throw new ServletException("Unable to load dependent profiles", e);
        }
    }

    // Xử lý tạo, sửa hoặc xóa hồ sơ phụ thuộc; mọi thao tác đều giới hạn trong tài khoản FAMILY hiện tại.
    private void saveFamilyRecipient(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        // Xác minh đăng nhập và vai trò trước mọi thao tác thay đổi hồ sơ.
        UserSessionDTO user = sessionUser(request, response);
        if (user == null) return;
        if (!"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setCharacterEncoding("UTF-8");
        try {
            // Xóa là thao tác riêng, chỉ cần ID; không dựng DTO hay đọc nội dung form hồ sơ.
            if ("delete".equals(request.getParameter("action"))) {
                // Service/DAO chỉ xóa nếu hồ sơ đúng chủ sở hữu và chưa được booking/SOS sử dụng.
                int recipientId = parseId(request.getParameter("recipientId"));
                boolean deleted = profileService.deleteFamilyDependent(recipientId, user.getUserId(), user.getRole());
                response.sendRedirect(request.getContextPath() + "/family/recipients?result="
                        + (deleted ? "deleted" : "inUse"));
                return;
            }
            // Chỉ action=update mới được coi là sửa; mọi form tạo mới sẽ đi theo nhánh tạo.
            boolean editing = "update".equals(request.getParameter("action"));
            // Tạo DTO từ dữ liệu form rồi chuyển qua Service để kiểm tra và lưu.
            HealthProfileDTO profile = readFamilyRecipient(request, editing);
            // Tệp PDF được gửi cùng form, kiểm tra kích thước/chữ ký rồi gắn vào DTO để lưu với hồ sơ.
            Part pdfPart = request.getPart("healthPdf");
            if (pdfPart != null && pdfPart.getSize() > 0) {
                if (pdfPart.getSize() > MAX_PDF_BYTES) {
                    request.getSession(true).setAttribute("dependentFormError", "Tệp PDF không được vượt quá 5 MB.");
                    response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
                    return;
                }
                byte[] pdfBytes;
                try (var input = pdfPart.getInputStream()) { pdfBytes = input.readAllBytes(); }
                if (pdfBytes.length < 5 || pdfBytes.length > MAX_PDF_BYTES
                        || pdfBytes[0] != '%' || pdfBytes[1] != 'P' || pdfBytes[2] != 'D'
                        || pdfBytes[3] != 'F' || pdfBytes[4] != '-') {
                    request.getSession(true).setAttribute("dependentFormError", "Tệp đã chọn không phải PDF hợp lệ.");
                    response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
                    return;
                }
                profile.setHealthPdf(pdfBytes);
                String submittedName = pdfPart.getSubmittedFileName();
                String safeName = submittedName == null ? "phieu-kham.pdf" : submittedName.replace('\\', '/');
                safeName = safeName.substring(safeName.lastIndexOf('/') + 1).replaceAll("[\\r\\n\\\"/]+", "_");
                profile.setHealthPdfFileName(safeName.length() > 255
                        ? safeName.substring(safeName.length() - 255) : safeName);
            }
            // Service xác thực dữ liệu và quyền sở hữu trước khi gọi DAO ghi hồ sơ người phụ thuộc.
            String error = profileService.saveFamilyDependent(profile, user.getUserId(), user.getRole(), editing);
            if (error != null) request.getSession(true).setAttribute("dependentFormError", error);
            response.sendRedirect(request.getContextPath() + "/family/recipients?result="
                    + (error == null ? (editing ? "updated" : "created") : "invalid"));
        } catch (DateTimeParseException | NumberFormatException e) {
            // Ngày hoặc ID không đúng định dạng: giữ thông báo trong session rồi quay lại màn hồ sơ.
            request.getSession(true).setAttribute("dependentFormError", "Ngày sinh hoặc số điện thoại chưa hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/family/recipients?result=invalid");
        } catch (SQLException | IllegalArgumentException e) {
            // Lỗi database hoặc lỗi nghiệp vụ ngoài dự kiến cần được ghi log đầy đủ.
            throw new ServletException("Unable to save dependent profile", e);
        }
    }

    private HealthProfileDTO readFamilyRecipient(HttpServletRequest request, boolean editing) {
        // Chuyển form phụ thuộc thành cùng kiểu DTO hồ sơ sức khỏe, để phần lưu/validation dùng chung Service.
        HealthProfileDTO profile = new HealthProfileDTO();
        // ID chỉ được đưa vào DTO khi form sửa; Service xác minh lại ID thuộc tài khoản FAMILY hiện tại.
        if (editing) profile.setRecipientId(parseId(request.getParameter("recipientId")));
        // Chuyển ngày sinh sang kiểu ngày; giá trị trống là null, giá trị sai định dạng được xử lý tại catch.
        profile.setFullName(trim(request.getParameter("fullName")));
        String dob = trim(request.getParameter("dob"));
        profile.setDob(dob.isEmpty() ? null : LocalDate.parse(dob));
        // Chuẩn hóa trường tùy chọn trước khi gán; chuỗi rỗng được lưu thành null.
        profile.setGender(trimToNull(request.getParameter("gender")));
        profile.setHomePhone(trimToNull(request.getParameter("homePhone")));
        profile.setAddress(trim(request.getParameter("address")));
        profile.setChronicConditions(trimToNull(request.getParameter("chronicConditions")));
        profile.setAllergies(trimToNull(request.getParameter("allergies")));
        profile.setHealthNotes(trimToNull(request.getParameter("healthNotes")));
        profile.setNearestHospitalName(trimToNull(request.getParameter("nearestHospitalName")));
        profile.setNearestHospitalPhone(trimToNull(request.getParameter("nearestHospitalPhone")));
        // Phần khám chi tiết sử dụng cùng bộ ánh xạ với hồ sơ cá nhân của người cao tuổi.
        profile.setExamination(readExamination(request));
        return profile;
    }

    private UserSessionDTO sessionUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Hàm dùng chung để lấy session; không tạo session mới nếu chưa đăng nhập.
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        return user;
    }

    // Lấy người dùng từ session và giới hạn quyền UC-05 cho FAMILY/ELDERLY.
    private UserSessionDTO currentUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Ngoài xác thực session, giới hạn route hồ sơ khách hàng cho hai role hợp lệ.
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        if (!"ELDERLY".equalsIgnoreCase(user.getRole()) && !"FAMILY".equalsIgnoreCase(user.getRole())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return user;
    }

    // Chuyển dữ liệu HTTP form sang DTO; Controller không tự ghi SQL/database.
    private void downloadHealthPdf(HttpServletRequest request, HttpServletResponse response, UserSessionDTO user)
            throws IOException, ServletException {
        try {
            // Lấy mã hồ sơ từ tham số yêu cầu; Service tìm theo cả mã hồ sơ và tài khoản đang đăng nhập.
            int recipientId = parseId(request.getParameter("id"));
            HealthProfileDTO profile = profileService.findProfile(recipientId, user.getUserId(), user.getRole());
            // Không tìm thấy hồ sơ, không có quyền xem hoặc chưa lưu PDF thì đều không trả nội dung tệp.
            if (profile == null || profile.getHealthPdf() == null || profile.getHealthPdf().length == 0) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            // Dùng tên tệp đã lưu, mã hóa theo UTF-8 để tên tiếng Việt hiển thị đúng trên trình duyệt.
            String name = profile.getHealthPdfFileName() == null ? "phieu-kham.pdf" : profile.getHealthPdfFileName();
            String encodedName = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
            response.setContentType("application/pdf");
            response.setHeader("X-Content-Type-Options", "nosniff");
            // PDF sức khỏe là dữ liệu riêng tư: yêu cầu trình duyệt không lưu bộ nhớ đệm dùng chung.
            response.setHeader("Cache-Control", "private, no-store");
            response.setHeader("Content-Disposition", "inline; filename*=UTF-8''" + encodedName);
            response.setContentLength(profile.getHealthPdf().length);
            // Gửi nguyên byte PDF đã lưu; không chuyển tệp qua thư mục hay tệp lưu rời trên máy chủ.
            response.getOutputStream().write(profile.getHealthPdf());
        } catch (NumberFormatException e) {
            // Mã hồ sơ sai định dạng không được dùng để dò tìm dữ liệu.
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException e) {
            // Ghi nhận lỗi đọc database ở tầng servlet để có thể truy vết nguyên nhân.
            throw new ServletException("Unable to load saved health examination PDF", e);
        }
    }

    private HealthProfileDTO readProfile(HttpServletRequest request, boolean editing) {
        // Tạo DTO rỗng để gom dữ liệu của form; đối tượng này sẽ được truyền sang Service kiểm tra và lưu.
        HealthProfileDTO r = new HealthProfileDTO();
        // Chỉ form sửa mới có recipientId; ID được parse để từ chối dữ liệu sai định dạng trước khi gọi Service.
        if (editing) r.setRecipientId(parseId(request.getParameter("recipientId")));
        // Họ tên và địa chỉ là trường bắt buộc, vì vậy giữ chuỗi rỗng để Service có thể trả lỗi required rõ ràng.
        r.setFullName(trim(request.getParameter("fullName")));
        // HTML date gửi yyyy-MM-dd; chuỗi rỗng chuyển thành null, ngày sai định dạng sẽ được xử lý ở doPost.
        String dob = trim(request.getParameter("dob"));
        r.setDob(dob.isEmpty() ? null : LocalDate.parse(dob));
        // Các trường tùy chọn được trim; giá trị rỗng đổi thành null để tránh lưu chuỗi chỉ có khoảng trắng.
        r.setGender(trimToNull(request.getParameter("gender")));
        r.setChronicConditions(trimToNull(request.getParameter("chronicConditions")));
        r.setAllergies(trimToNull(request.getParameter("allergies")));
        r.setHealthNotes(trimToNull(request.getParameter("healthNotes")));
        r.setAddress(trim(request.getParameter("address")));
        r.setHomePhone(trimToNull(request.getParameter("homePhone")));
        r.setNearestHospitalName(trimToNull(request.getParameter("nearestHospitalName")));
        r.setNearestHospitalPhone(trimToNull(request.getParameter("nearestHospitalPhone")));
        // Mẫu khám chi tiết được tách thành DTO con để Service có thể kiểm tra/lưu cùng hồ sơ chính.
        r.setExamination(readExamination(request));
        return r;
    }

    private HealthExaminationDTO readExamination(HttpServletRequest request) {
        // Tạo DTO con chứa các mục của giấy khám sức khỏe; hàm chỉ ánh xạ dữ liệu, không thực hiện validation hay SQL.
        HealthExaminationDTO exam = new HealthExaminationDTO();
        // Nhóm thông tin giấy tờ, nghề nghiệp và người liên hệ khẩn cấp.
        exam.setIdentityNumber(param(request, "exam.identityNumber"));
        exam.setIdentityIssueDate(param(request, "exam.identityIssueDate"));
        exam.setIdentityIssuePlace(param(request, "exam.identityIssuePlace"));
        exam.setOccupation(param(request, "exam.occupation"));
        exam.setEmergencyContactName(param(request, "exam.emergencyContactName"));
        exam.setEmergencyContactPhone(param(request, "exam.emergencyContactPhone"));
        // Nhóm tiền sử gia đình/bản thân và tình trạng tiêm chủng trên phiếu.
        exam.setFamilyHistory(param(request, "exam.familyHistory"));
        exam.setPersonalHistory(param(request, "exam.personalHistory"));
        exam.setVaccineBcg(param(request, "exam.vaccineBcg"));
        exam.setVaccineDpt(param(request, "exam.vaccineDpt"));
        exam.setVaccineMeasles(param(request, "exam.vaccineMeasles"));
        exam.setVaccineJapaneseEncephalitis(param(request, "exam.vaccineJapaneseEncephalitis"));
        exam.setVaccineHepatitisB(param(request, "exam.vaccineHepatitisB"));
        exam.setVaccineOther(param(request, "exam.vaccineOther"));
        // Nhóm bệnh hiện tại và thuốc: các trường này còn có thể được dùng để tạo lịch nhắc thuốc.
        exam.setCurrentIllness(param(request, "exam.currentIllness"));
        exam.setCurrentMedications(param(request, "exam.currentMedications"));
        exam.setMedicationDosage(param(request, "exam.medicationDosage"));
        exam.setMedicationTiming(param(request, "exam.medicationTiming"));
        // Sinh hiệu dùng String ở DTO để giữ nguyên cách nhập/đọc từ PDF; Service kiểm tra số và định dạng sau đó.
        exam.setHeightCm(param(request, "exam.heightCm"));
        exam.setWeightKg(param(request, "exam.weightKg"));
        exam.setPulse(param(request, "exam.pulse"));
        exam.setBloodPressure(param(request, "exam.bloodPressure"));
        // Kết quả khám lâm sàng theo từng chuyên khoa; mỗi thuộc tính ánh xạ trực tiếp từ name trong JSP.
        exam.setPhysicalClassification(param(request, "exam.physicalClassification"));
        exam.setCardiovascularExam(param(request, "exam.cardiovascularExam"));
        exam.setRespiratoryExam(param(request, "exam.respiratoryExam"));
        exam.setDigestiveExam(param(request, "exam.digestiveExam"));
        exam.setRenalUrinaryExam(param(request, "exam.renalUrinaryExam"));
        exam.setNeurologicalExam(param(request, "exam.neurologicalExam"));
        exam.setMentalExam(param(request, "exam.mentalExam"));
        exam.setOtherClinicalExam(param(request, "exam.otherClinicalExam"));
        exam.setVisionExam(param(request, "exam.visionExam"));
        exam.setEyeConditions(param(request, "exam.eyeConditions"));
        exam.setEntExam(param(request, "exam.entExam"));
        exam.setEntConditions(param(request, "exam.entConditions"));
        exam.setDentalExam(param(request, "exam.dentalExam"));
        exam.setDentalConditions(param(request, "exam.dentalConditions"));
        // Kết quả cận lâm sàng, kết luận và thông tin người lập/đọc phiếu.
        exam.setLaboratoryResults(param(request, "exam.laboratoryResults"));
        exam.setOverallConclusion(param(request, "exam.overallConclusion"));
        exam.setHealthAdvice(param(request, "exam.healthAdvice"));
        exam.setExaminationDate(param(request, "exam.examinationDate"));
        exam.setRequesterName(param(request, "exam.requesterName"));
        exam.setExaminerName(param(request, "exam.examinerName"));
        return exam;
    }

    // Chuẩn hóa một trường của form chi tiết; chuỗi trống được lưu thành null.
    private String param(HttpServletRequest request, String name) {
        return trimToNull(request.getParameter(name));
    }

    // Chuyển mã chuỗi sang số nguyên; dữ liệu sai định dạng sẽ được nhánh bắt lỗi của request xử lý.
    private int parseId(String value) { return Integer.parseInt(value); }
    // Bảo đảm giá trị không null và bỏ khoảng trắng ở hai đầu trước khi gán vào DTO.
    private String trim(String value) { return value == null ? "" : value.trim(); }
    // Dùng cho trường không bắt buộc: chuỗi rỗng sau khi trim được đổi thành null.
    private String trimToNull(String value) { String v = trim(value); return v.isEmpty() ? null : v; }
}
