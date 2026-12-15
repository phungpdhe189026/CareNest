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
 * Controller của UC lịch nhắc thuốc.
 * Nhận request từ JSP, kiểm tra session, chuyển dữ liệu form thành DTO,
 * gọi Service xử lý nghiệp vụ rồi forward/redirect để trả kết quả.
 * Controller không truy vấn database trực tiếp.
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
        // Không tải dữ liệu nếu người dùng chưa đăng nhập.
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        try {
            // Chỉ lấy những hồ sơ mà tài khoản này được phép xem.
            List<CareRecipientOptionDTO> recipients = service.findRecipients(user.getUserId(), user.getRole());
            request.setAttribute("recipients", recipients);
            request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
            request.setAttribute("today", LocalDate.now());
            if (!recipients.isEmpty()) {
                // Chọn hồ sơ từ query string; nếu chưa chọn thì lấy hồ sơ đầu tiên.
                int recipientId = selectedRecipientId(request, recipients);
                CareRecipientOptionDTO selected = recipients.stream()
                        .filter(r -> r.getRecipientId() == recipientId).findFirst().orElseThrow();
                request.setAttribute("selectedRecipientId", recipientId);
                request.setAttribute("selectedRecipient", selected);
                // FAMILY có thể chỉ xem hồ sơ người cao tuổi đã liên kết;
                // chỉ hồ sơ người phụ thuộc do FAMILY tạo mới được quản lý lịch thuốc.
                request.setAttribute("canManage", selected.isManageable());
                // Lấy các lời nhắc thuộc hồ sơ đã chọn.
                request.setAttribute("reminders", service.findReminders(recipientId, user.getUserId(), user.getRole()));

                // Khi URL có action=edit, chuẩn bị DTO cho form sửa.
                if ("edit".equals(request.getParameter("action")) && selected.isManageable()) {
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
            // Forward vì JSP cần dùng các thuộc tính vừa gắn vào request.
            request.getRequestDispatcher(VIEW).forward(request, response);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException | IllegalArgumentException e) {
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
            // action xác định thao tác của form: tạo, sửa, ngừng nhắc hoặc ghi nhận liều.
            String action = request.getParameter("action");
            int recipientId = parseId(request.getParameter("recipientId"));
            String result;
            if ("save".equals(action) || "update".equals(action)) {
                // Gom các trường form vào DTO; cờ editing phân biệt thêm mới và cập nhật.
                MedicationReminderDTO dto = readForm(request);
                boolean editing = "update".equals(action);
                result = service.save(dto, user.getUserId(), user.getRole(), editing) ? "saved" : "notAllowed";
            } else if ("deactivate".equals(action)) {
                // Ngừng lời nhắc bằng trạng thái hoạt động, không xóa lịch sử thuốc.
                result = service.deactivate(parseId(request.getParameter("reminderId")),
                        user.getUserId(), user.getRole()) ? "deactivated" : "notAllowed";
            } else if ("intake".equals(action)) {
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
            response.sendRedirect(request.getContextPath() + "/customer/medications?error=invalid");
        } catch (IllegalArgumentException e) {
            response.sendRedirect(request.getContextPath() + "/customer/medications?recipientId="
                    + safeRecipientId(request) + "&error=invalid");
        } catch (SQLException e) {
            throw new ServletException("Unable to update medication reminders", e);
        }
    }

    private MedicationReminderDTO readForm(HttpServletRequest request) {
        MedicationReminderDTO dto = new MedicationReminderDTO();
        // Hồ sơ đích là bắt buộc để Service/DAO giới hạn quyền sở hữu.
        dto.setRecipientId(parseId(request.getParameter("recipientId")));
        // ID lời nhắc chỉ có khi cập nhật lịch đã tồn tại.
        if ("update".equals(request.getParameter("action"))) dto.setReminderId(parseId(request.getParameter("reminderId")));
        dto.setMedicationName(request.getParameter("medicationName"));
        dto.setDosageInstruction(request.getParameter("dosageInstruction"));
        // Chuỗi HTML time/date được đổi sang kiểu Java; giá trị rỗng thành null.
        String time = request.getParameter("reminderTime");
        dto.setReminderTime(time == null || time.isBlank() ? null : LocalTime.parse(time));
        String start = request.getParameter("startDate");
        dto.setStartDate(start == null || start.isBlank() ? null : LocalDate.parse(start));
        String end = request.getParameter("endDate");
        dto.setEndDate(end == null || end.isBlank() ? null : LocalDate.parse(end));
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
