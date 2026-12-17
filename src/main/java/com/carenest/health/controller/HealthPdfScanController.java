package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.google.gson.Gson;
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

/** Extracts selectable PDF text for the health-profile form without storing the uploaded file. */
@WebServlet(name = "HealthPdfScanController", urlPatterns = "/customer/health/scan-pdf")
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 6L * 1024 * 1024,
        fileSizeThreshold = 1024 * 1024)
public class HealthPdfScanController extends HttpServlet {

    private static final long MAX_PDF_BYTES = 5L * 1024 * 1024;
    private static final int MAX_PDF_PAGES = 10;
    private static final Gson GSON = new Gson();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = request.getSession(false) == null ? null
                : (UserSessionDTO) request.getSession(false).getAttribute("currentUser");
        if (user == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.");
            return;
        }
        String role = user.getRole();
        if (!"ELDERLY".equalsIgnoreCase(role) && !"FAMILY".equalsIgnoreCase(role)) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, "Bạn không có quyền quét hồ sơ sức khỏe.");
            return;
        }

        Part pdfPart = null;
        try {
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
            byte[] pdfBytes;
            try (var input = pdfPart.getInputStream()) {
                pdfBytes = input.readAllBytes();
            }
            if (pdfBytes.length > MAX_PDF_BYTES) {
                writeError(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                        "PDF vượt quá giới hạn 5 MB.");
                return;
            }
            if (!hasPdfSignature(pdfBytes)) {
                writeError(response, HttpServletResponse.SC_UNSUPPORTED_MEDIA_TYPE, "Tệp đã chọn không phải PDF hợp lệ.");
                return;
            }

            try (PDDocument document = Loader.loadPDF(pdfBytes)) {
                if (document.getNumberOfPages() > MAX_PDF_PAGES) {
                    writeError(response, HttpServletResponse.SC_BAD_REQUEST,
                            "PDF có quá 10 trang; hãy chọn phiếu khám ngắn hơn.");
                    return;
                }
                String text = new PDFTextStripper().getText(document);
                response.setCharacterEncoding("UTF-8");
                response.setContentType("application/json");
                String extractedText = text == null ? "" : text;
                GSON.toJson(Map.of("text", extractedText,
                        "pages", document.getNumberOfPages(),
                        "fields", extractFields(extractedText)), response.getWriter());
            }
        } catch (IllegalStateException tooLarge) {
            writeError(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                    "PDF vượt quá giới hạn 5 MB.");
        } catch (org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException passwordProtected) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "PDF đang được bảo vệ bằng mật khẩu.");
        } catch (IOException pdfError) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Không đọc được nội dung PDF này.");
        } finally {
            if (pdfPart != null) {
                try {
                    pdfPart.delete();
                } catch (IOException ignored) {
                    // The servlet container removes multipart temporary files when the request ends.
                }
            }
        }
    }

    private boolean hasPdfSignature(byte[] bytes) {
        return bytes.length >= 5 && bytes[0] == '%'
                && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
    }

    /** Map the labels in the uploaded health form to the names used by the JSP inputs. */
    private Map<String, String> extractFields(String text) {
        Map<String, String> fields = new LinkedHashMap<>();
        put(fields, "fullName", valueAfterLabel(text, "Họ và tên", "Ngày sinh"));
        put(fields, "dob", toIsoDate(valueAfterLabel(text, "Ngày sinh", "Giới tính")));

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
        Matcher number = Pattern.compile("\\d{1,3}(?:[.,]\\d)?").matcher(value);
        return number.find() ? number.group().replace(',', '.') : "";
    }

    private String toIsoDate(String value) {
        Matcher date = Pattern.compile("(?<!\\d)(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})(?!\\d)").matcher(value);
        if (!date.find()) return "";
        return String.format(Locale.ROOT, "%04d-%02d-%02d", Integer.parseInt(date.group(3)),
                Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1)));
    }

    private void put(Map<String, String> fields, String name, String value) {
        if (value != null && !value.isBlank()) fields.put(name, value.trim());
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        GSON.toJson(Map.of("error", message), response.getWriter());
    }
}
