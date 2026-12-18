package com.carenest.health.service;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Xử lý nghiệp vụ quét phiếu khám PDF: kiểm tra tệp, ngăn quét trùng,
 * trích xuất văn bản và ánh xạ nội dung sang các trường của biểu mẫu hồ sơ.
 */
public class HealthPdfScanService {

    // Giới hạn tải lên đồng nhất với biểu mẫu lưu hồ sơ; tránh nạp tệp lớn vào bộ nhớ.
    private static final long MAX_PDF_BYTES = 5L * 1024 * 1024;
    // Chặn phiếu nhiều trang bất thường để việc trích xuất diễn ra trong giới hạn hợp lý.
    private static final int MAX_PDF_PAGES = 10;
    // Nhận dạng các nhãn/định dạng thường xuất hiện trên phiếu khám sức khỏe.
    private static final Pattern BLOOD_PRESSURE = Pattern.compile(
            "(?iu)Huyết áp\\s*[:.\\s]*(\\d{2,3})[^\\d/]{0,20}/[^\\d]{0,20}(\\d{2,3})");
    private static final Pattern FORM_DATE = Pattern.compile(
            "(?iu)Ngày\\s*[.\\s]*(\\d{1,2})[.\\s]*tháng\\s*[.\\s]*(\\d{1,2})[.\\s]*năm\\s*[.\\s]*(\\d{4})");
    private static final Pattern NUMBER = Pattern.compile("\\d{1,3}(?:[.,]\\d)?");
    private static final Pattern ISO_DATE_SOURCE = Pattern.compile(
            "(?<!\\d)(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})(?!\\d)");

    // Kiểm tra tệp trùng thông qua Service hồ sơ; lớp quét không truy cập DAO trực tiếp.
    private final HealthProfileService healthProfileService;

    public HealthPdfScanService() {
        // Cấu hình mặc định dùng Service thật của ứng dụng.
        this(new HealthProfileService());
    }

    // Cho phép thay HealthProfileService khi cần kiểm thử đơn vị trong cùng package.
    HealthPdfScanService(HealthProfileService healthProfileService) {
        this.healthProfileService = healthProfileService;
    }

    /**
     * Kiểm tra tệp tải lên, từ chối PDF đã lưu trùng và trả nội dung đã đọc
     * để Controller gửi về giao diện dưới dạng JSON.
     */
    public ScanResult scan(byte[] pdfBytes, int userId, String role)
            throws ScanException, SQLException {
        // Kiểm tra rỗng trước mọi thao tác với mảng byte để tránh lỗi chỉ số khi xem chữ ký.
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new ScanException(400, "Vui lòng chọn tệp PDF.");
        }
        if (pdfBytes.length > MAX_PDF_BYTES) {
            throw new ScanException(413, "PDF vượt quá giới hạn 5 MB.");
        }
        if (!hasPdfSignature(pdfBytes)) {
            throw new ScanException(415, "Tệp đã chọn không phải PDF hợp lệ.");
        }
        if (healthProfileService.hasDuplicateHealthPdf(userId, role, pdfBytes)) {
            throw new ScanException(409,
                    "Phiếu PDF này đã được lưu trong hồ sơ của bạn; không thể quét trùng lần nữa.");
        }

        // PDFBox tự đóng tài liệu khi hoàn tất, kể cả khi phát hiện lỗi hoặc trích xuất thất bại.
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            if (document.getNumberOfPages() > MAX_PDF_PAGES) {
                throw new ScanException(400, "PDF có quá 10 trang; hãy chọn phiếu khám ngắn hơn.");
            }
            // PDFTextStripper chỉ đọc lớp chữ có sẵn trong PDF; PDF scan dạng ảnh cần OCR riêng.
            String text = new PDFTextStripper().getText(document);
            String extractedText = text == null ? "" : text;
            // Trả cả văn bản gốc để người dùng đối chiếu và các trường đã ánh xạ để tự điền form.
            return new ScanResult(extractedText, document.getNumberOfPages(), extractFields(extractedText));
        } catch (org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException passwordProtected) {
            throw new ScanException(400, "PDF đang được bảo vệ bằng mật khẩu.");
        } catch (IOException unreadablePdf) {
            throw new ScanException(400, "Không đọc được nội dung PDF này.");
        }
    }

    private boolean hasPdfSignature(byte[] bytes) {
        // Kiểm tra dấu nhận diện bên trong nội dung tệp, không dựa vào tên đuôi hoặc MIME từ trình duyệt.
        return bytes.length >= 5 && bytes[0] == '%'
                && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
    }

    /** Ánh xạ nhãn trên phiếu khám thành tên trường mà biểu mẫu JSP sử dụng. */
    private Map<String, String> extractFields(String text) {
        // Giữ thứ tự trường ổn định để kết quả JSON dễ kiểm tra và dò lỗi ánh xạ.
        Map<String, String> fields = new LinkedHashMap<>();
        // Thông tin cá nhân: tên, ngày sinh và giới tính.
        put(fields, "fullName", valueAfterLabel(text, "Họ và tên", "Ngày sinh"));
        put(fields, "dob", toIsoDate(valueAfterLabel(text, "Ngày sinh", "Giới tính")));

        String gender = valueAfterLabel(text, "Giới tính", null).toLowerCase(Locale.ROOT);
        if (gender.startsWith("nam")) put(fields, "gender", "MALE");
        else if (gender.startsWith("nữ") || gender.startsWith("nu")) put(fields, "gender", "FEMALE");

        // Thông tin giấy tờ, địa chỉ và các đầu mối liên hệ.
        put(fields, "exam.identityNumber", valueAfterLabel(text, "Số CCCD", "Ngày cấp"));
        put(fields, "exam.identityIssueDate", toIsoDate(valueAfterLabel(text, "Ngày cấp", null)));
        put(fields, "address", valueAfterLabel(text, "Địa chỉ hiện tại", null));
        put(fields, "exam.occupation", valueAfterLabel(text, "Nghề nghiệp", "Số điện thoại"));
        put(fields, "homePhone", valueAfterLabel(text, "Số điện thoại", "Người liên hệ khẩn cấp"));
        put(fields, "exam.emergencyContactName", valueAfterLabel(text, "Người liên hệ khẩn cấp", "SĐT"));
        put(fields, "exam.emergencyContactPhone", valueAfterLabel(text, "SĐT", null));

        // Chỉ lấy phần số của chiều cao/cân nặng; huyết áp giữ định dạng tâm thu/tâm trương.
        put(fields, "exam.heightCm", firstNumber(valueAfterLabel(text, "Chiều cao", "cm")));
        put(fields, "exam.weightKg", firstNumber(valueAfterLabel(text, "Cân nặng", "kg")));
        Matcher pressure = BLOOD_PRESSURE.matcher(text);
        if (pressure.find()) put(fields, "exam.bloodPressure", pressure.group(1) + "/" + pressure.group(2));

        // Tiền sử, bệnh đang điều trị, dị ứng và thuốc; tên khóa phải khớp thuộc tính name trong JSP.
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

        // Ngày trên phiếu dùng chữ, đổi sang yyyy-MM-dd để phù hợp với ô ngày của biểu mẫu.
        Matcher formDate = FORM_DATE.matcher(text);
        if (formDate.find()) {
            put(fields, "exam.examinationDate", String.format(Locale.ROOT, "%04d-%02d-%02d",
                    Integer.parseInt(formDate.group(3)), Integer.parseInt(formDate.group(2)),
                    Integer.parseInt(formDate.group(1))));
        }
        return fields;
    }

    private String valueAfterLabel(String text, String label, String stopLabel) {
        // PDF thường đặt nhiều trường trên cùng dòng; nhãn kế tiếp giúp cắt đúng giá trị hiện tại.
        String wanted = label.toLowerCase(Locale.ROOT);
        for (String line : text.split("\\R")) {
            String lower = line.toLowerCase(Locale.ROOT);
            int start = lower.indexOf(wanted);
            if (start < 0) continue;
            // Lấy phần chữ nằm sau nhãn cần tìm trên dòng đó.
            String value = line.substring(start + label.length());
            if (stopLabel != null) {
                int stop = value.toLowerCase(Locale.ROOT).indexOf(stopLabel.toLowerCase(Locale.ROOT));
                if (stop >= 0) value = value.substring(0, stop);
            }
            // Loại dấu chấm dẫn dòng và khoảng trắng bao quanh trước khi trả kết quả.
            value = cleanValue(value);
            if (!value.isBlank()) return value;
        }
        return "";
    }

    private String cleanValue(String value) {
        // Chuẩn hóa các dấu chấm, dấu hai chấm và gạch dưới thường dùng để điền dòng trống trên phiếu.
        return value.replaceFirst("^\\s*\\([^)]*\\)\\s*[:：]\\s*", "")
                .replaceFirst("^[\\s:：.·…_]+", "")
                .replaceFirst("[\\s:：.·…_]+$", "").trim();
    }

    private String firstNumber(String value) {
        // Hỗ trợ dấu phẩy thập phân trên tài liệu tiếng Việt, đổi sang dấu chấm cho ô số HTML.
        Matcher number = NUMBER.matcher(value);
        return number.find() ? number.group().replace(',', '.') : "";
    }

    private String toIsoDate(String value) {
        // Chuyển dd/MM/yyyy hoặc dd-MM-yyyy thành yyyy-MM-dd; chuỗi không nhận dạng trả về rỗng.
        Matcher date = ISO_DATE_SOURCE.matcher(value);
        if (!date.find()) return "";
        return String.format(Locale.ROOT, "%04d-%02d-%02d", Integer.parseInt(date.group(3)),
                Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1)));
    }

    private void put(Map<String, String> fields, String name, String value) {
        // Không trả trường rỗng để JavaScript không ghi đè dữ liệu biểu mẫu người dùng đã có.
        if (value != null && !value.isBlank()) fields.put(name, value.trim());
    }

    /** Kết quả nội bộ của bước quét, được Controller đóng gói thành JSON HTTP. */
    public record ScanResult(String text, int pages, Map<String, String> fields) { }

    /** Lỗi đầu vào PDF kèm mã HTTP phù hợp để Controller tạo phản hồi JSON. */
    public static final class ScanException extends Exception {
        // Mã trạng thái giúp Service báo loại lỗi mà không phụ thuộc vào đối tượng HTTP.
        private final int status;

        public ScanException(int status, String message) {
            super(message);
            this.status = status;
        }

        public int getStatus() {
            // Controller dùng mã này để phản hồi lỗi 400, 409, 413 hoặc 415 cho trình duyệt.
            return status;
        }
    }
}
