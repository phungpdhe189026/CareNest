package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.dto.CareRecipientOptionDTO;
import com.carenest.health.dto.MedicationReminderDTO;
import com.carenest.health.service.MedicationReminderService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Bộ điều khiển theo mô hình MVC cho màn lịch nhắc uống thuốc.
 *
 * <p>Khi truy cập {@code /customer/medications}, bộ điều khiển nạp danh sách hồ sơ người được chăm sóc,
 * chọn một hồ sơ mà tài khoản hiện tại có quyền truy cập, rồi tải lịch nhắc
 * tương ứng để hiển thị trong {@code customer/medications.jsp}. Với
 * {@code action=edit}, Controller nạp thêm một DTO để điền vào form sửa.</p>
 *
 * <p>Khi biểu mẫu được gửi, bộ điều khiển nhận thao tác tạo/cập nhật lịch, ngừng nhắc hoặc ghi
 * nhận liều thuốc. Dữ liệu form được chuyển thành DTO; Service kiểm tra luật
 * nghiệp vụ và DAO thực hiện truy vấn có giới hạn theo chủ sở hữu. Sau POST,
 * rồi chuyển hướng về trang danh sách để tải lại mà không gửi lặp dữ liệu.</p>
 *
 * <p>Bộ điều khiển chỉ điều phối yêu cầu HTTP và giao diện; không chứa SQL hay tự quyết
 * định quyền sở hữu hồ sơ.</p>
 */
@WebServlet(name = "MedicationReminderController", urlPatterns = "/customer/medications")
public class MedicationReminderController extends HttpServlet {
    // JSP hiển thị danh sách hồ sơ, lịch thuốc và form thêm/sửa.
    private static final String VIEW = "/WEB-INF/views/customer/medications.jsp";

    // Service kiểm tra vai trò, dữ liệu và gọi DAO.
    private final MedicationReminderService service = new MedicationReminderService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Yêu cầu tải trang chỉ đọc dữ liệu và dựng giao diện; không thay đổi lịch nhắc trong cơ sở dữ liệu.
        // Không tải dữ liệu nếu người dùng chưa đăng nhập.
        UserSessionDTO user = currentUser(request, response);
        // currentUser đã redirect đến login nếu thiếu session, nên dừng để tránh dùng user null.
        if (user == null) return;
        try {
            // Tầng nghiệp vụ trả về đúng các hồ sơ mà vai trò/tài khoản hiện tại có thể xem hoặc quản lý.
            // Chỉ lấy những hồ sơ mà tài khoản này được phép xem.
            List<CareRecipientOptionDTO> recipients = service.findRecipients(user.getUserId(), user.getRole());
            request.setAttribute("recipients", recipients);
            request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
            request.setAttribute("today", LocalDate.now());
            if (!recipients.isEmpty()) {
                // recipientId lấy từ query string chỉ là lựa chọn giao diện; selectedRecipientId kiểm tra nó có trong danh sách được phép.
                // Chọn hồ sơ từ query string; nếu chưa chọn thì lấy hồ sơ đầu tiên.
                int recipientId = selectedRecipientId(request, recipients);
                CareRecipientOptionDTO selected = recipients.stream()
                        .filter(r -> r.getRecipientId() == recipientId).findFirst().orElseThrow();
                request.setAttribute("selectedRecipientId", recipientId);
                request.setAttribute("selectedRecipient", selected);
                // FAMILY có thể chỉ xem hồ sơ người cao tuổi đã liên kết;
                // chỉ hồ sơ người phụ thuộc do FAMILY tạo mới được quản lý lịch thuốc.
                request.setAttribute("canManage", selected.isManageable());
                // Có thể chỉ xem lịch ở hồ sơ được liên kết; quyền tạo/sửa được quyết định riêng qua canManage.
                // Lấy các lời nhắc thuộc hồ sơ đã chọn.
                request.setAttribute("reminders", service.findReminders(recipientId, user.getUserId(), user.getRole()));

                // Khi URL có action=edit, chuẩn bị DTO cho form sửa.
                if ("edit".equals(request.getParameter("action")) && selected.isManageable()) {
                    // Không nạp form sửa nếu tài khoản chỉ có quyền xem hồ sơ.
                    MedicationReminderDTO editing = service.findReminder(parseId(request.getParameter("id")),
                            user.getUserId(), user.getRole());
                    if (editing == null || editing.getRecipientId() != recipientId) {
                        response.sendRedirect(request.getContextPath() + "/customer/medications?recipientId="
                                + recipientId + "&result=notFound");
                        return;
                    }
                    request.setAttribute("editingReminder", editing);
                }
            }
            // Chuyển tiếp sang JSP để trang dùng các dữ liệu vừa gắn vào yêu cầu hiện tại.
            request.getRequestDispatcher(VIEW).forward(request, response);
        } catch (NumberFormatException e) {
            // ID hồ sơ/nhắc sai định dạng hoặc không thuộc danh sách cho phép thì không để trang tiếp tục với ID đó.
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException | IllegalArgumentException e) {
            // Lỗi truy vấn được giữ nguyên nguyên nhân để Tomcat ghi log phục vụ sửa lỗi.
            throw new ServletException("Unable to load medication reminders", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Đọc nội dung form tiếng Việt theo UTF-8.
        request.setCharacterEncoding("UTF-8");
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        try {
            // Đọc action trước để chỉ chạy đúng một thao tác; action không nằm trong whitelist bị từ chối.
            // Trường action xác định thao tác: tạo, sửa, ngừng nhắc hoặc ghi nhận liều.
            String action = request.getParameter("action");
            int recipientId = parseId(request.getParameter("recipientId"));
            String result;
            if ("save".equals(action) || "update".equals(action)) {
                // readForm đổi chuỗi HTML thành DTO/LocalDate/LocalTime; Service sẽ kiểm tra dữ liệu lần cuối.
                // Gom các trường form vào DTO; cờ editing phân biệt thêm mới và cập nhật.
                MedicationReminderDTO dto = readForm(request);
                boolean editing = "update".equals(action);
                result = service.save(dto, user.getUserId(), user.getRole(), editing) ? "saved" : "notAllowed";
            } else if ("deactivate".equals(action)) {
                // Ngừng nhắc giữ lại bản ghi và lịch sử, thay vì xóa dữ liệu thuốc khỏi database.
                // Ngừng lời nhắc bằng trạng thái hoạt động, không xóa lịch sử thuốc.
                result = service.deactivate(parseId(request.getParameter("reminderId")),
                        user.getUserId(), user.getRole()) ? "deactivated" : "notAllowed";
            } else if ("intake".equals(action)) {
                // status chỉ hợp lệ nếu Service nhận TAKEN hoặc SKIPPED và người dùng có quyền với reminderId.
                // Ghi nhận hôm nay người dùng đã uống hoặc bỏ qua liều thuốc.
                result = service.recordIntake(parseId(request.getParameter("reminderId")), user.getUserId(),
                        user.getRole(), request.getParameter("status")) ? "recorded" : "notAllowed";
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            // Dùng redirect sau POST để refresh trang không gửi lặp lại thao tác.
            response.sendRedirect(request.getContextPath() + "/customer/medications?recipientId="
                    + recipientId + "&result=" + result);
        } catch (NumberFormatException | DateTimeParseException e) {
            // ID/ngày/giờ nhập không đúng định dạng thì trả về thông báo lỗi thay vì ghi dữ liệu chưa hợp lệ.
            response.sendRedirect(request.getContextPath() + "/customer/medications?error=invalid");
        } catch (IllegalArgumentException e) {
            // Service ném lỗi khi thiếu trường bắt buộc, sai khoảng ngày hoặc vượt giới hạn độ dài.
            response.sendRedirect(request.getContextPath() + "/customer/medications?recipientId="
                    + safeRecipientId(request) + "&error=invalid");
        } catch (SQLException e) {
            // Lỗi lưu/đọc database là lỗi hệ thống, không giả làm lỗi dữ liệu người dùng.
            throw new ServletException("Unable to update medication reminders", e);
        }
    }

    private MedicationReminderDTO readForm(HttpServletRequest request) {
        // DTO là gói dữ liệu trao đổi Controller -> Service; không chứa SQL hay thao tác lưu.
        MedicationReminderDTO dto = new MedicationReminderDTO();
        // Hồ sơ đích là bắt buộc để Service/DAO giới hạn quyền sở hữu.
        dto.setRecipientId(parseId(request.getParameter("recipientId")));
        // ID lời nhắc chỉ có khi cập nhật lịch đã tồn tại.
        if ("update".equals(request.getParameter("action"))) dto.setReminderId(parseId(request.getParameter("reminderId")));
        // Văn bản được Service trim và kiểm tra độ dài; Controller không tự lưu giá trị này.
        dto.setMedicationName(request.getParameter("medicationName"));
        dto.setDosageInstruction(request.getParameter("dosageInstruction"));
        // Chuỗi HTML time/date được đổi sang kiểu Java; giá trị rỗng thành null.
        String time = request.getParameter("reminderTime");
        dto.setReminderTime(time == null || time.isBlank() ? null : LocalTime.parse(time));
        String start = request.getParameter("startDate");
        dto.setStartDate(start == null || start.isBlank() ? null : LocalDate.parse(start));
        String end = request.getParameter("endDate");
        dto.setEndDate(end == null || end.isBlank() ? null : LocalDate.parse(end));
        // Ghi chú là tùy chọn; tầng nghiệp vụ chuẩn hóa giá trị trước khi gọi lớp truy cập dữ liệu.
        dto.setNote(request.getParameter("note"));
        return dto;
    }

    private int selectedRecipientId(HttpServletRequest request, List<CareRecipientOptionDTO> recipients) {
        String raw = request.getParameter("recipientId");
        // Mặc định hiển thị hồ sơ đầu tiên nếu URL chưa chỉ định hồ sơ.
        if (raw == null || raw.isBlank()) return recipients.get(0).getRecipientId();
        int id = parseId(raw);
        // Không cho chọn ID tùy ý ngoài danh sách hồ sơ mà Service trả về.
        if (recipients.stream().noneMatch(r -> r.getRecipientId() == id)) {
            throw new NumberFormatException("Profile is not accessible");
        }
        return id;
    }

    private int parseId(String raw) {
        // Chặn chuỗi không phải số hoặc quá dài trước khi chuyển sang int.
        if (raw == null || !raw.matches("[0-9]{1,10}")) throw new NumberFormatException();
        return Integer.parseInt(raw);
    }

    private String safeRecipientId(HttpServletRequest request) {
        // Chỉ giữ recipientId hợp lệ khi đưa lại vào URL báo lỗi.
        String value = request.getParameter("recipientId");
        return value != null && value.matches("[0-9]{1,10}") ? value : "";
    }

    private UserSessionDTO currentUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Không tạo session mới ở đây; chỉ dùng session đã đăng nhập.
        Object value = request.getSession(false) == null ? null
                : request.getSession(false).getAttribute("currentUser");
        if (value instanceof UserSessionDTO user) return user;
        // Chưa đăng nhập thì điều hướng đến trang đăng nhập.
        response.sendRedirect(request.getContextPath() + "/login");
        return null;
    }
}
