package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.service.HealthPdfScanService;
import com.carenest.health.service.HealthPdfScanService.ScanException;
import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

/**
 * Nhận yêu cầu quét PDF từ giao diện, xác thực phiên và trả kết quả JSON.
 * Việc kiểm tra nội dung, đọc PDF và ánh xạ trường được giao cho Service.
 */
@WebServlet(name = "HealthPdfScanController", urlPatterns = "/customer/health/scan-pdf")
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 6L * 1024 * 1024,
        fileSizeThreshold = 1024 * 1024)
public class HealthPdfScanController extends HttpServlet {

    // Gson chuyển dữ liệu kết quả và lỗi thành JSON mà JavaScript ở JSP đọc được.
    private static final Gson GSON = new Gson();
    // Controller không tự phân tích PDF; toàn bộ xử lý nội dung giao cho tầng Service.
    private final HealthPdfScanService scanService = new HealthPdfScanService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Endpoint được JavaScript gọi bằng fetch nên phản hồi luôn là JSON, không forward sang JSP.
        // Không tạo session mới ở đây: yêu cầu quét chỉ hợp lệ với người dùng đã đăng nhập.
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.");
            return;
        }

        // Chỉ hai vai trò quản lý hồ sơ được dùng chức năng quét trên biểu mẫu này.
        String role = user.getRole();
        if (!"ELDERLY".equalsIgnoreCase(role) && !"FAMILY".equalsIgnoreCase(role)) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN,
                    "Bạn không có quyền quét hồ sơ sức khỏe.");
            return;
        }

        Part pdfPart = null;
        try {
            // Đọc đúng phần tệp có tên "file" do JavaScript gửi lên; tệp chỉ tồn tại tạm trong request này.
            pdfPart = request.getPart("file");
            if (pdfPart == null || pdfPart.getSize() == 0) {
                writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Vui lòng chọn tệp PDF.");
                return;
            }
            if (pdfPart.getSize() > 5L * 1024 * 1024) {
                writeError(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                        "PDF vượt quá giới hạn 5 MB.");
                return;
            }

            byte[] pdfBytes;
            try (var input = pdfPart.getInputStream()) {
                // Đưa phần tệp tạm thành byte để có thể truyền xuống Service; chưa lưu tệp vào database.
                pdfBytes = input.readAllBytes();
            }

            // Service đọc PDF và trả văn bản, số trang cùng các trường để giao diện tự điền.
            HealthPdfScanService.ScanResult result = scanService.scan(
                    pdfBytes, user.getUserId(), role);
            response.setCharacterEncoding("UTF-8");
            response.setContentType("application/json");
            // JSON gồm văn bản trích xuất, số trang và bản đồ giá trị theo tên trường JSP.
            GSON.toJson(Map.of("text", result.text(), "pages", result.pages(),
                    "fields", result.fields()), response.getWriter());
        } catch (ScanException invalidPdf) {
            // Service báo lỗi nghiệp vụ kèm trạng thái HTTP; Controller chỉ chuyển thành JSON.
            writeError(response, invalidPdf.getStatus(), invalidPdf.getMessage());
        } catch (IllegalStateException tooLarge) {
            // Servlet container có thể từ chối request trước khi đọc xong phần multipart.
            writeError(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                    "PDF vượt quá giới hạn 5 MB.");
        } catch (SQLException databaseError) {
            // Ghi chi tiết lỗi ở log máy chủ, chỉ trả thông báo tổng quát về phía trình duyệt.
            getServletContext().log("Unable to check for a duplicate health PDF.", databaseError);
            writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Không kiểm tra được PDF trùng lặp lúc này. Vui lòng thử lại.");
        } finally {
            // Xóa bản multipart tạm; PDF gốc chỉ được lưu khi biểu mẫu hồ sơ được gửi thành công.
            if (pdfPart != null) {
                try {
                    pdfPart.delete();
                } catch (IOException ignored) {
                    // Servlet container sẽ dọn tệp tạm khi kết thúc request nếu thao tác này thất bại.
                }
            }
        }
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        // Chuẩn hóa mọi phản hồi lỗi về cùng cấu trúc JSON để JavaScript hiển thị thống nhất.
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        GSON.toJson(Map.of("error", message), response.getWriter());
    }
}
