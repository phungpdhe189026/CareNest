package com.carenest.common.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Real SMS OTP delivery utility powered by TextBee Android SMS Gateway.
 * Reads configuration dynamically from {@code src/main/resources/sms.properties}.
 */
public final class SmsUtil {

    private static final Logger LOGGER = Logger.getLogger(SmsUtil.class.getName());
    private static final String PROPERTIES_FILE = "sms.properties";
    private static final String PLACEHOLDER_PREFIX = "nhap_";
    private static final String DEFAULT_TEXTBEE_BASE_URL = "https://api.textbee.dev";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private SmsUtil() {
    }

    public static boolean isConfigured() {
        Properties props = loadProperties();
        if (props == null) {
            return false;
        }
        String baseUrl = trimOrDefault(props.getProperty("sms.textbee.baseUrl"), DEFAULT_TEXTBEE_BASE_URL);
        String apiKey = trimOrEmpty(props.getProperty("sms.textbee.apiKey"));
        return !baseUrl.isEmpty() && isRealValue(apiKey);
    }

    /**
     * Converts a Vietnamese phone number (e.g. 0901234567) to international E.164 format (+84901234567).
     */
    public static String toE164Vietnam(String phone) {
        if (phone == null) {
            return "";
        }
        String cleaned = phone.replaceAll("[\\s\\-.()]+", "");
        if (cleaned.startsWith("+")) {
            return cleaned;
        }
        if (cleaned.startsWith("0084")) {
            return "+" + cleaned.substring(2);
        }
        if (cleaned.startsWith("84") && cleaned.length() >= 11) {
            return "+" + cleaned;
        }
        if (cleaned.startsWith("0") && cleaned.length() >= 10) {
            return "+84" + cleaned.substring(1);
        }
        return cleaned;
    }

    /**
     * Sends a 6-digit OTP SMS through TextBee Android SMS Gateway.
     */
    public static void sendOtpSms(String phone, String otpCode, String purpose) throws OtpDeliveryException {
        String recipient = toE164Vietnam(phone);
        if (recipient.isEmpty() || !recipient.startsWith("+")) {
            throw new OtpDeliveryException("Số điện thoại không đúng định dạng để gửi SMS OTP.");
        }

        Properties cfg = loadProperties();
        if (cfg == null) {
            throw new OtpDeliveryException(
                    "Chưa tìm thấy file cấu hình SMS (src/main/resources/sms.properties).");
        }

        String baseUrl = stripTrailingSlash(
                trimOrDefault(cfg.getProperty("sms.textbee.baseUrl"), DEFAULT_TEXTBEE_BASE_URL));
        String apiKey = trimOrEmpty(cfg.getProperty("sms.textbee.apiKey"));
        String deviceId = trimOrEmpty(cfg.getProperty("sms.textbee.deviceId"));
        String simSlotRaw = trimOrEmpty(cfg.getProperty("sms.textbee.simSlotIndex"));

        if (!isRealValue(apiKey)) {
            throw new OtpDeliveryException(
                    "Hệ thống chưa cấu hình TextBee API Key trong src/main/resources/sms.properties.");
        }

        // Plain GSM-7 ASCII stays inside 1 SMS segment and passes carrier filters reliably
        String actionLabel = "RESET_PASSWORD".equals(purpose) ? "dat lai mat khau" : "dang nhap";
        String smsText = "[AnTamCare] Ma OTP " + actionLabel + " cua ban la: " + otpCode
                + " (hieu luc 5 phut). Khong chia se ma nay cho bat ky ai.";

        String endpoint = !isRealValue(deviceId)
                ? baseUrl + "/api/v1/gateway/send-sms"
                : baseUrl + "/api/v1/gateway/devices/"
                        + URLEncoder.encode(deviceId, StandardCharsets.UTF_8) + "/send-sms";

        JsonObject payload = new JsonObject();
        JsonArray recipients = new JsonArray();
        recipients.add(recipient);
        payload.add("recipients", recipients);
        payload.addProperty("message", smsText);
        if (!simSlotRaw.isEmpty()) {
            try {
                payload.addProperty("simSlotIndex", Integer.parseInt(simSlotRaw));
            } catch (NumberFormatException ignored) {
                LOGGER.log(Level.WARNING, "Invalid sms.textbee.simSlotIndex value: {0}", simSlotRaw);
            }
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                LOGGER.log(Level.INFO, "[AnTamCare SMS] Sent OTP SMS ({0}) via TextBee to {1}",
                        new Object[]{purpose, recipient});
                return;
            }

            LOGGER.log(Level.SEVERE, "TextBee API failed: status={0}, body={1}",
                    new Object[]{status, response.body()});
            if (status == 401 || status == 403) {
                throw new OtpDeliveryException(
                        "Xác thực cổng SMS TextBee thất bại (API Key không hợp lệ). Vui lòng kiểm tra sms.properties.");
            }
            if (status == 404) {
                throw new OtpDeliveryException(
                        "Không tìm thấy thiết bị Android trên TextBee (kiểm tra deviceId hoặc app TextBee đang bật trên điện thoại).");
            }
            if (status == 429) {
                throw new OtpDeliveryException(
                        "Tài khoản TextBee đã vượt giới hạn gửi tin nhắn trong ngày/tháng. Vui lòng thử lại sau hoặc dùng Email OTP.");
            }
            if (status == 400) {
                throw new OtpDeliveryException(
                        "TextBee từ chối yêu cầu gửi SMS (kiểm tra SĐT nhận +84..., SIM trên máy, hoặc deviceId trong sms.properties).");
            }
            throw new OtpDeliveryException(
                    "Cổng SMS TextBee trả về lỗi (" + status
                            + "). Vui lòng kiểm tra điện thoại Android đã kết nối mạng và bật app TextBee.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OtpDeliveryException("Quá trình gửi SMS OTP bị gián đoạn.", e);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Network error calling TextBee API at " + endpoint, e);
            throw new OtpDeliveryException(
                    "Không kết nối được tới máy chủ TextBee. Vui lòng kiểm tra mạng Internet và thử lại.", e);
        }
    }

    private static Properties loadProperties() {
        try (InputStream is = SmsUtil.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (is == null) {
                return null;
            }
            Properties props = new Properties();
            props.load(new InputStreamReader(is, StandardCharsets.UTF_8));
            return props;
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Unable to read " + PROPERTIES_FILE, e);
            return null;
        }
    }

    private static boolean isRealValue(String value) {
        return value != null && !value.isEmpty() && !value.startsWith(PLACEHOLDER_PREFIX);
    }

    private static String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static String trimOrDefault(String value, String fallback) {
        String trimmed = trimOrEmpty(value);
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private static String stripTrailingSlash(String url) {
        String result = url;
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
