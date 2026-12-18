package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.google.gson.Gson;
import com.carenest.health.dao.HealthProfileDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Bộ điều khiển phụ trợ cho nút quét phiếu khám PDF trên hai biểu mẫu hồ sơ sức khỏe.
 *
 * <p>Đường dẫn này nhận tệp tạm từ trình duyệt, xác thực phiên đăng nhập/vai trò, dung lượng,
 * chữ ký PDF, số trang và kiểm tra tệp đã lưu trùng hay chưa. PDFBox trích xuất
 * phần văn bản có thể chọn được; các nhãn trong phiếu được ánh xạ sang tên input
 * mà JSP sử dụng rồi trả về JSON để JavaScript điền vào biểu mẫu.</p>
 *
 * <p>Endpoint này không tự lưu hồ sơ. Người dùng kiểm tra dữ liệu sau khi quét
 * và gửi biểu mẫu chính; tệp tạm được xóa khi yêu cầu kết thúc. Tệp quét dạng ảnh
 * không có lớp văn bản sẽ không được nhận dạng bằng OCR trong luồng này.</p>
 */
@WebServlet(name = "HealthPdfScanController", urlPatterns = "/customer/health/scan-pdf")
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 6L * 1024 * 1024,
        fileSizeThreshold = 1024 * 1024)
public class HealthPdfScanController extends HttpServlet {

    private static final long MAX_PDF_BYTES = 5L * 1024 * 1024;
    private static final int MAX_PDF_PAGES = 10;
    private static final Gson GSON = new Gson();
    private final HealthProfileDAO profileDAO = new HealthProfileDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // Đường dẫn trả JSON cho JavaScript gọi bằng fetch; không chuyển tiếp tới JSP và không lưu hồ sơ tại đây.
        // Người dùng phải có phiên đăng nhập; chức năng quét được dùng trong hai biểu mẫu ELDERLY/FAMILY.
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.");
            return;
        }
        // Chỉ chủ hồ sơ và người thân quản lý hồ sơ phụ thuộc mới được gửi PDF tới chức năng quét.
        String role = user.getRole();
        if (!"ELDERLY".equalsIgnoreCase(role) && !"FAMILY".equalsIgnoreCase(role)) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "Bạn không có quyền quét hồ sơ sức khỏe.");
            return;
        }

        Part pdfPart = null;
        try {
            // Tệp mang tên trường "file" trong FormData; phần này chỉ tồn tại tạm trong yêu cầu hiện tại.
            pdfPart = request.getPart("file");
            if (pdfPart == null || pdfPart.getSize() == 0) {
                writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Vui lòng chọn tệp PDF.");
                return;
            }
            if (pdfPart.getSize() > MAX_PDF_BYTES) {
                writeError(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                        "PDF vượt quá giới hạn 5 MB.");
                return;
            }
            // Đọc tệp vào bộ nhớ trong giới hạn 5 MB để kiểm tra chữ ký, tệp trùng và trích xuất nội dung.
            byte[] pdfBytes;
            try (var input = pdfPart.getInputStream()) {
                pdfBytes = input.readAllBytes();
            }
            if (pdfBytes.length > MAX_PDF_BYTES) {
                writeError(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                        "PDF vượt quá giới hạn 5 MB.");
                return;
            }
            // Loại nội dung và tên tệp có thể bị giả mạo, nên kiểm tra phần đầu PDF từ chính dữ liệu byte.
            if (!hasPdfSignature(pdfBytes)) {
                writeError(response, HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE, "Tệp đã chọn không phải PDF hợp lệ.");
                return;
            }

            // So sánh mã băm với PDF đã lưu của cùng tài khoản để ngăn người dùng quét trùng phiếu.
            if (profileDAO.hasDuplicateHealthPdf(user.getUserId(), role, pdfBytes)) {
                writeError(response, HttpServletResponse.SC_CONFLICT,
                        "Phiếu PDF này đã được lưu trong hồ sơ của bạn; không thể quét trùng lần nữa.");
                return;
            }

            // Cơ chế tự đóng tài nguyên bảo đảm PDFBox đóng tài liệu kể cả khi trích xuất hoặc tạo JSON gặp lỗi.
            try (PDDocument document = Loader.loadPDF(pdfBytes)) {
                if (document.getNumberOfPages() > MAX_PDF_PAGES) {
                    writeError(response, HttpServletResponse.SC_BAD_REQUEST,
                            "PDF có quá 10 trang; hãy chọn phiếu khám ngắn hơn.");
                    return;
                }
                // PDFTextStripper đọc lớp chữ có sẵn trong PDF; không nhận dạng chữ từ ảnh scan thuần.
                String text = new PDFTextStripper().getText(document);
                response.setCharacterEncoding("UTF-8");
                response.setContentType("application/json");
                String extractedText = text == null ? "" : text;
                GSON.toJson(Map.of("text", extractedText,
                        "pages", document.getNumberOfPages(),
                        // Trả cả văn bản đọc được để kiểm tra và các trường đã ánh xạ để biểu mẫu tự điền.
                        "fields", extractFields(extractedText)), response.getWriter());
            }
        } catch (IllegalStateException tooLarge) {
            // Bộ phân tích tệp tải lên có thể báo lỗi nếu tổng yêu cầu vượt giới hạn cấu hình.
            writeError(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                    "PDF vượt quá giới hạn 5 MB.");
        } catch (org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException passwordProtected) {
            // PDF có mật khẩu không thể đọc tự động; báo client để người dùng chọn bản không khóa.
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "PDF đang được bảo vệ bằng mật khẩu.");
        } catch (java.sql.SQLException databaseError) {
            // Ghi nhật ký lỗi kiểm tra tệp trùng ở máy chủ; phản hồi không tiết lộ thông tin kết nối database.
            getServletContext().log("Unable to check for a duplicate health PDF.", databaseError);
            writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Không kiểm tra được PDF trùng lặp lúc này. Vui lòng thử lại.");
        } catch (IOException pdfError) {
            // Tệp hỏng hoặc không giải mã được sẽ nhận mã HTTP 400 thay vì lỗi máy chủ 500.
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Không đọc được nội dung PDF này.");
        } finally {
            // Xóa multipart tạm dù thành công hay lỗi; bản PDF gốc chỉ được lưu khi form hồ sơ chính được gửi.
            if (pdfPart != null) {
                try {
                    pdfPart.delete();
                } catch (IOException ignored) {
                    // Máy chủ ứng dụng sẽ tự xóa tệp tạm khi request kết thúc nếu thao tác xóa tại đây thất bại.
                }
            }
        }
    }

    private boolean hasPdfSignature(byte[] bytes) {
        return bytes.length >= 5 && bytes[0] == '%'
                && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
    }

    /** Ánh xạ nhãn trên phiếu khám thành tên trường mà biểu mẫu JSP sử dụng. */
    private Map<String, String> extractFields(String text) {
        // LinkedHashMap giữ thứ tự trường để nội dung JSON dễ kiểm tra khi cần điều chỉnh bộ quét.
        Map<String, String> fields = new LinkedHashMap<>();
        // Nhãn cần khớp mẫu phiếu; tên khóa cần khớp thuộc tính name của ô nhập trong JSP.
        put(fields, "fullName", valueAfterLabel(text, "Họ và tên", "Ngày sinh"));
        put(fields, "dob", toIsoDate(valueAfterLabel(text, "Ngày sinh", "Giới tính")));

        // Ô chọn giới tính nhận giá trị MALE/FEMALE; đổi chữ đọc từ phiếu sang đúng giá trị của biểu mẫu.
        String gender = valueAfterLabel(text, "Giới tính", null).toLowerCase(Locale.ROOT);
        if (gender.startsWith("nam")) put(fields, "gender", "MALE");
        else if (gender.startsWith("nữ") || gender.startsWith("nu")) put(fields, "gender", "FEMALE");

        put(fields, "exam.identityNumber", valueAfterLabel(text, "Số CCCD", "Ngày cấp"));
        put(fields, "exam.identityIssueDate", toIsoDate(valueAfterLabel(text, "Ngày cấp", null)));
        put(fields, "address", valueAfterLabel(text, "Địa chỉ hiện tại", null));
        put(fields, "exam.occupation", valueAfterLabel(text, "Nghề nghiệp", "Số điện thoại"));
        put(fields, "homePhone", valueAfterLabel(text, "Số điện thoại", "Người liên hệ khẩn cấp"));
        put(fields, "exam.emergencyContactName", valueAfterLabel(text, "Người liên hệ khẩn cấp", "SĐT"));
        put(fields, "exam.emergencyContactPhone", valueAfterLabel(text, "SĐT", null));

        put(fields, "exam.heightCm", firstNumber(valueAfterLabel(text, "Chiều cao", "cm")));
        put(fields, "exam.weightKg", firstNumber(valueAfterLabel(text, "Cân nặng", "kg")));
        Matcher pressure = Pattern.compile("(?iu)Huyết áp\\s*[:.\\s]*(\\d{2,3})[^\\d/]{0,20}/[^\\d]{0,20}(\\d{2,3})")
                .matcher(text);
        if (pressure.find()) put(fields, "exam.bloodPressure", pressure.group(1) + "/" + pressure.group(2));

        String illness = valueAfterLabel(text, "Bệnh đang mắc / tiền sử bệnh", "Bệnh nền");
        String chronic = valueAfterLabel(text, "Bệnh nền", "Tiền sử phẫu thuật / nằm viện");
        put(fields, "exam.currentIllness", illness);
        put(fields, "chronicConditions", chronic.isBlank() ? illness : chronic);
        put(fields, "exam.personalHistory", valueAfterLabel(text, "Tiền sử phẫu thuật / nằm viện", null));
        put(fields, "allergies", valueAfterLabel(text, "Dị ứng", null));
        put(fields, "exam.currentMedications", valueAfterLabel(text, "Thuốc đang sử dụng", "Liều dùng"));
        put(fields, "exam.medicationDosage", valueAfterLabel(text, "Liều dùng", "Sử dụng vào lúc"));
        put(fields, "exam.medicationTiming", valueAfterLabel(text, "Sử dụng vào lúc", "Tiền sử bệnh gia đình"));
        put(fields, "exam.familyHistory", valueAfterLabel(text, "Tiền sử bệnh gia đình (nếu có)", null));
        put(fields, "healthNotes", valueAfterLabel(text, "Ghi chú / kết quả khám gần đây", null));

        Matcher formDate = Pattern.compile("(?iu)Ngày\\s*[.\\s]*(\\d{1,2})[.\\s]*tháng\\s*[.\\s]*(\\d{1,2})[.\\s]*năm\\s*[.\\s]*(\\d{4})")
                .matcher(text);
        if (formDate.find()) {
            put(fields, "exam.examinationDate", String.format(Locale.ROOT, "%04d-%02d-%02d",
                    Integer.parseInt(formDate.group(3)), Integer.parseInt(formDate.group(2)),
                    Integer.parseInt(formDate.group(1))));
        }

        return fields;
    }

    private String valueAfterLabel(String text, String label, String stopLabel) {
        // Đọc giá trị phía sau nhãn trên cùng dòng; nhãn kế tiếp ngăn nội dung trường bên cạnh bị lấy lẫn.
        String wanted = label.toLowerCase(Locale.ROOT);
        for (String line : text.split("\\R")) {
            String lower = line.toLowerCase(Locale.ROOT);
            int start = lower.indexOf(wanted);
            if (start < 0) continue;
            String value = line.substring(start + label.length());
            if (stopLabel != null) {
                int stop = value.toLowerCase(Locale.ROOT).indexOf(stopLabel.toLowerCase(Locale.ROOT));
                if (stop >= 0) value = value.substring(0, stop);
            }
            value = cleanValue(value);
            if (!value.isBlank()) return value;
        }
        return "";
    }

    private String cleanValue(String value) {
        return value.replaceFirst("^\\s*\\([^)]*\\)\\s*[:：]\\s*", "")
                .replaceFirst("^[\\s:：.·…_]+", "")
                .replaceFirst("[\\s:：.·…_]+$", "").trim();
    }

    private String firstNumber(String value) {
        // Với chiều cao/cân nặng, chỉ lấy phần số và đổi dấu phẩy thập phân thành dấu chấm cho ô số của biểu mẫu.
        Matcher number = Pattern.compile("\\d{1,3}(?:[.,]\\d)?").matcher(value);
        return number.find() ? number.group().replace(',', '.') : "";
    }

    private String toIsoDate(String value) {
        // Đổi ngày dd/MM/yyyy trên phiếu thành yyyy-MM-dd theo định dạng của ô ngày trong biểu mẫu.
        Matcher date = Pattern.compile("(?<!\\d)(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})(?!\\d)").matcher(value);
        if (!date.find()) return "";
        return String.format(Locale.ROOT, "%04d-%02d-%02d", Integer.parseInt(date.group(3)),
                Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1)));
    }

    private void put(Map<String, String> fields, String name, String value) {
        // Bỏ qua trường không đọc được để không ghi đè giá trị người dùng đã có bằng chuỗi rỗng.
        if (value != null && !value.isBlank()) fields.put(name, value.trim());
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        GSON.toJson(Map.of("error", message), response.getWriter());
    }
}
