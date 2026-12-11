package com.carenest.common.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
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
import java.util.Base64;
import java.util.Properties;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Real SMS OTP delivery utility supporting eSMS.vn REST API, TextBee Android SMS Gateway, and Twilio REST API.
 * Reads provider and credentials dynamically from {@code src/main/resources/sms.properties}.
 */
public final class SmsUtil {

    private static final Logger LOGGER = Logger.getLogger(SmsUtil.class.getName());
    private static final String PROPERTIES_FILE = "sms.properties";
    private static final String PLACEHOLDER_PREFIX = "nhap_";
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
        String provider = trimOrDefault(props.getProperty("sms.provider"), "esms").toLowerCase();
        if ("twilio".equals(provider)) {
            String sid = trimOrEmpty(props.getProperty("sms.twilio.accountSid"));
            String token = trimOrEmpty(props.getProperty("sms.twilio.authToken"));
            String from = trimOrEmpty(props.getProperty("sms.twilio.fromNumber"));
            String msgSid = trimOrEmpty(props.getProperty("sms.twilio.messagingServiceSid"));
            boolean hasSender = (!from.isEmpty() && !from.startsWith(PLACEHOLDER_PREFIX))
                    || (!msgSid.isEmpty() && !msgSid.startsWith(PLACEHOLDER_PREFIX));
            return isRealValue(sid) && isRealValue(token) && hasSender;
        }
        if ("esms".equals(provider)) {
            String baseUrl = trimOrDefault(props.getProperty("sms.esms.baseUrl"), "https://rest.esms.vn");
            String apiKey = trimOrEmpty(props.getProperty("sms.esms.apiKey"));
            String secretKey = trimOrEmpty(props.getProperty("sms.esms.secretKey"));
            return !baseUrl.isEmpty() && isRealValue(apiKey) && isRealValue(secretKey);
        }
        String baseUrl = trimOrEmpty(props.getProperty("sms.textbee.baseUrl"));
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
     * Converts a Vietnamese phone number (+84..., 84..., 0...) to standard 0-prefixed local format (e.g. 0901234567).
     */
    public static String toLocalVietnamPhone(String phone) {
        if (phone == null) {
            return "";
        }
        String cleaned = phone.replaceAll("[\\s\\-.()]+", "");
        if (cleaned.startsWith("+84") && cleaned.length() >= 12) {
            return "0" + cleaned.substring(3);
        }
        if (cleaned.startsWith("0084") && cleaned.length() >= 13) {
            return "0" + cleaned.substring(4);
        }
        if (cleaned.startsWith("84") && cleaned.length() >= 11) {
            return "0" + cleaned.substring(2);
        }
        return cleaned;
    }

    /**
     * Sends a 6-digit OTP SMS through the configured provider (eSMS, TextBee, or Twilio).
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

        // Plain GSM-7 ASCII fits in 1 SMS segment and passes Vietnam carrier brand/URL filters
        String actionLabel = "RESET_PASSWORD".equals(purpose) ? "dat lai mat khau" : "dang nhap";
        String smsText = "[AnTamCare] Ma OTP " + actionLabel + " cua ban la: " + otpCode
                + " (hieu luc 5 phut). Khong chia se ma nay cho bat ky ai.";

        String provider = trimOrDefault(cfg.getProperty("sms.provider"), "esms").toLowerCase();
        if ("esms".equals(provider)) {
            sendViaEsms(cfg, toLocalVietnamPhone(phone), otpCode, actionLabel, smsText, purpose);
        } else if ("twilio".equals(provider)) {
            sendViaTwilio(cfg, recipient, smsText, purpose);
        } else if ("textbee".equals(provider)) {
            sendViaTextBee(cfg, recipient, smsText, purpose);
        } else {
            throw new OtpDeliveryException(
                    "Nhà cung cấp SMS không hợp lệ trong sms.properties: " + provider);
        }
    }

    private static void sendViaTwilio(Properties cfg, String recipient, String smsText, String purpose)
            throws OtpDeliveryException {
        String accountSid = trimOrEmpty(cfg.getProperty("sms.twilio.accountSid"));
        String authToken = trimOrEmpty(cfg.getProperty("sms.twilio.authToken"));
        String fromNumber = trimOrEmpty(cfg.getProperty("sms.twilio.fromNumber"));
        String messagingServiceSid = trimOrEmpty(cfg.getProperty("sms.twilio.messagingServiceSid"));

        if (!isRealValue(accountSid) || !isRealValue(authToken)
                || (!isRealValue(fromNumber) && !isRealValue(messagingServiceSid))) {
            throw new OtpDeliveryException(
                    "Hệ thống chưa cấu hình đủ Twilio (accountSid, authToken, fromNumber) trong src/main/resources/sms.properties.");
        }

        String endpoint = "https://api.twilio.com/2010-04-01/Accounts/"
                + URLEncoder.encode(accountSid, StandardCharsets.UTF_8) + "/Messages.json";

        StringBuilder form = new StringBuilder();
        form.append("To=").append(URLEncoder.encode(recipient, StandardCharsets.UTF_8));
        if (isRealValue(messagingServiceSid)) {
            form.append("&MessagingServiceSid=").append(URLEncoder.encode(messagingServiceSid, StandardCharsets.UTF_8));
        } else {
            form.append("&From=").append(URLEncoder.encode(fromNumber, StandardCharsets.UTF_8));
        }
        form.append("&Body=").append(URLEncoder.encode(smsText, StandardCharsets.UTF_8));

        String basicAuth = Base64.getEncoder().encodeToString(
                (accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .header("Authorization", "Basic " + basicAuth)
                .POST(HttpRequest.BodyPublishers.ofString(form.toString(), StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                LOGGER.log(Level.INFO, "[AnTamCare SMS] Sent OTP SMS ({0}) via Twilio to {1}",
                        new Object[]{purpose, recipient});
                return;
            }

            LOGGER.log(Level.SEVERE, "Twilio API failed: status={0}, body={1}", new Object[]{status, response.body()});
            Integer twilioCode = extractTwilioErrorCode(response.body());
            if (status == 401) {
                throw new OtpDeliveryException(
                        "Xác thực Twilio thất bại. Vui lòng kiểm tra Account SID và Auth Token trong sms.properties.");
            }
            if (twilioCode != null && twilioCode == 21608) {
                throw new OtpDeliveryException(
                        "Tài khoản Twilio Trial chỉ gửi được tới SĐT đã xác minh (Verified Caller IDs) trong Twilio Console.");
            }
            if (twilioCode != null && twilioCode == 21408) {
                throw new OtpDeliveryException(
                        "Chưa bật quyền gửi SMS tới Việt Nam (+84). Vui lòng tick Vietnam (+84) ở mục Geo Permissions trên Twilio.");
            }
            if (twilioCode != null && (twilioCode == 21211 || twilioCode == 21606)) {
                throw new OtpDeliveryException(
                        "Số điện thoại gửi/nhận Twilio không hợp lệ (cần đúng dạng +84... / +1...).");
            }
            String codeHint = twilioCode != null ? (" (Mã Twilio " + twilioCode + ")") : (" (HTTP " + status + ")");
            throw new OtpDeliveryException(
                    "Không thể gửi SMS qua Twilio" + codeHint + ". Vui lòng kiểm tra cấu hình Twilio Console.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OtpDeliveryException("Quá trình gửi SMS OTP qua Twilio bị gián đoạn.", e);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Network error calling Twilio API at " + endpoint, e);
            throw new OtpDeliveryException(
                    "Không kết nối được tới máy chủ Twilio. Vui lòng kiểm tra kết nối Internet và thử lại.", e);
        }
    }

    private static void sendViaTextBee(Properties cfg, String recipient, String smsText, String purpose)
            throws OtpDeliveryException {
        String baseUrl = stripTrailingSlash(trimOrDefault(cfg.getProperty("sms.textbee.baseUrl"), "https://api.textbee.dev"));
        String apiKey = trimOrEmpty(cfg.getProperty("sms.textbee.apiKey"));
        String deviceId = trimOrEmpty(cfg.getProperty("sms.textbee.deviceId"));
        String simSlotRaw = trimOrEmpty(cfg.getProperty("sms.textbee.simSlotIndex"));

        if (!isRealValue(apiKey)) {
            throw new OtpDeliveryException(
                    "Hệ thống chưa cấu hình TextBee API Key trong src/main/resources/sms.properties.");
        }

        String endpoint = !isRealValue(deviceId)
                ? baseUrl + "/api/v1/gateway/send-sms"
                : baseUrl + "/api/v1/gateway/devices/" + URLEncoder.encode(deviceId, StandardCharsets.UTF_8) + "/send-sms";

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
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                LOGGER.log(Level.INFO, "[AnTamCare SMS] Sent OTP SMS ({0}) via TextBee to {1}",
                        new Object[]{purpose, recipient});
                return;
            }

            LOGGER.log(Level.SEVERE, "TextBee API failed: status={0}, body={1}", new Object[]{status, response.body()});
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
                    "Cổng SMS TextBee trả về lỗi (" + status + "). Vui lòng kiểm tra điện thoại Android đã kết nối mạng và bật app TextBee.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OtpDeliveryException("Quá trình gửi SMS OTP bị gián đoạn.", e);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Network error calling TextBee API at " + endpoint, e);
            throw new OtpDeliveryException(
                    "Không kết nối được tới máy chủ TextBee. Vui lòng kiểm tra mạng Internet và thử lại.", e);
        }
    }

    private static void sendViaEsms(Properties cfg, String localPhone, String otpCode, String actionLabel,
                                    String defaultSmsText, String purpose)
            throws OtpDeliveryException {
        String baseUrl = stripTrailingSlash(trimOrDefault(cfg.getProperty("sms.esms.baseUrl"), "https://rest.esms.vn"));
        String apiKey = trimOrEmpty(cfg.getProperty("sms.esms.apiKey"));
        String secretKey = trimOrEmpty(cfg.getProperty("sms.esms.secretKey"));
        String smsType = trimOrDefault(cfg.getProperty("sms.esms.smsType"), "2");
        String brandname = trimOrEmpty(cfg.getProperty("sms.esms.brandname"));
        String isUnicode = trimOrDefault(cfg.getProperty("sms.esms.isUnicode"), "0");
        String sandbox = trimOrDefault(cfg.getProperty("sms.esms.sandbox"), "0");
        String contentTemplate = trimOrEmpty(cfg.getProperty("sms.esms.contentTemplate"));

        if (!isRealValue(apiKey) || !isRealValue(secretKey)) {
            throw new OtpDeliveryException(
                    "Hệ thống chưa cấu hình eSMS ApiKey / SecretKey trong src/main/resources/sms.properties.");
        }

        String content = isRealValue(contentTemplate)
                ? contentTemplate
                        .replace("{OTP}", otpCode)
                        .replace("{P}", otpCode)
                        .replace("{ACTION}", actionLabel)
                : defaultSmsText;

        JsonObject payload = new JsonObject();
        payload.addProperty("ApiKey", apiKey);
        payload.addProperty("SecretKey", secretKey);
        payload.addProperty("Phone", localPhone);
        payload.addProperty("Content", content);
        payload.addProperty("SmsType", smsType);
        payload.addProperty("IsUnicode", isUnicode);
        payload.addProperty("RequestId", UUID.randomUUID().toString());
        if (isRealValue(brandname)) {
            payload.addProperty("Brandname", brandname);
        }
        if ("1".equals(sandbox)) {
            payload.addProperty("Sandbox", "1");
        }

        String endpoint = baseUrl + "/MainService.svc/json/SendMultipleMessage_V4_post_json/";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            String body = response.body();
            if (status < 200 || status >= 300) {
                LOGGER.log(Level.SEVERE, "eSMS HTTP error: status={0}, body={1}", new Object[]{status, body});
                throw new OtpDeliveryException("Cổng eSMS trả về lỗi HTTP " + status + ". Vui lòng thử lại sau.");
            }

            JsonObject json = parseJsonObject(body);
            String codeResult = extractJsonString(json, "CodeResult");
            String errorMsg = extractJsonString(json, "ErrorMessage");
            String smsId = extractJsonString(json, "SMSID");

            if ("100".equals(codeResult)) {
                LOGGER.log(Level.INFO, "[AnTamCare SMS] Sent OTP SMS ({0}) via eSMS to {1} (SMSID={2})",
                        new Object[]{purpose, localPhone, smsId != null ? smsId : "-"});
                return;
            }

            LOGGER.log(Level.SEVERE, "eSMS API failed: CodeResult={0}, body={1}", new Object[]{codeResult, body});
            if ("101".equals(codeResult)) {
                throw new OtpDeliveryException(
                        "Xác thực eSMS thất bại (sai ApiKey hoặc SecretKey trong sms.properties).");
            }
            if ("102".equals(codeResult)) {
                throw new OtpDeliveryException("Tài khoản eSMS hiện đang bị khóa.");
            }
            if ("103".equals(codeResult)) {
                throw new OtpDeliveryException("Tài khoản eSMS không đủ số dư để gửi tin nhắn.");
            }
            if ("104".equals(codeResult)) {
                throw new OtpDeliveryException(
                        "Brandname hoặc SmsType trên eSMS chưa đúng/chưa được duyệt (kiểm tra sms.esms.brandname và sms.esms.smsType).");
            }
            String detail = (errorMsg != null && !errorMsg.isBlank()) ? (" - " + errorMsg) : "";
            throw new OtpDeliveryException(
                    "Gửi SMS qua eSMS thất bại (CodeResult=" + (codeResult != null ? codeResult : "unknown")
                            + detail + "). Kiểm tra SmsType, Brandname và Content Template trong sms.properties.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OtpDeliveryException("Quá trình gửi SMS OTP qua eSMS bị gián đoạn.", e);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Network error calling eSMS API at " + endpoint, e);
            throw new OtpDeliveryException(
                    "Không kết nối được tới máy chủ eSMS (rest.esms.vn). Vui lòng kiểm tra kết nối Internet.", e);
        }
    }

    private static JsonObject parseJsonObject(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return JsonParser.parseString(body).getAsJsonObject();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String extractJsonString(JsonObject obj, String memberName) {
        if (obj == null || !obj.has(memberName) || obj.get(memberName).isJsonNull()) {
            return null;
        }
        try {
            return obj.get(memberName).getAsString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Integer extractTwilioErrorCode(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
            if (obj.has("code") && !obj.get("code").isJsonNull()) {
                return obj.get("code").getAsInt();
            }
        } catch (Exception ignored) {
        }
        return null;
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
