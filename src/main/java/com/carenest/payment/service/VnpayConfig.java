package com.carenest.payment.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * Shared VNPAY request signing and callback verification for bookings and device orders.
 */
public class VnpayConfig {

    // Sandbox credentials (replace with your registered VNPAY Sandbox merchant credentials)
    public static final String VNP_PAY_URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    public static final String VNP_RETURN_PATH = "/payment/vnpay/return";
    public static final String VNP_TMN_CODE = System.getenv("VNPAY_TMN_CODE") != null
            ? System.getenv("VNPAY_TMN_CODE") : "Q5SX4Z9G";
    public static final String VNP_HASH_SECRET = System.getenv("VNPAY_HASH_SECRET") != null
            ? System.getenv("VNPAY_HASH_SECRET") : "KNNIQXFVJJIVJVCPJDSFPXGJRQLTWVSM";
    public static final String VNP_VERSION = "2.1.0";
    public static final String VNP_COMMAND = "pay";
    public static final String VNP_ORDER_TYPE = "other";

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private VnpayConfig() {
    }

    public static String hmacSHA512(final String key, final String data) {
        try {
            if (key == null || data == null) {
                throw new NullPointerException("Key and data must not be null");
            }
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            byte[] hmacKeyBytes = key.getBytes(StandardCharsets.UTF_8);
            SecretKeySpec secretKey = new SecretKeySpec(hmacKeyBytes, "HmacSHA512");
            hmac512.init(secretKey);
            byte[] result = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(2 * result.length);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC SHA512", ex);
        }
    }

    private static String encodeFields(Map<String, String> fields) {
        StringJoiner query = new StringJoiner("&");
        new TreeMap<>(fields).forEach((name, value) -> {
            if (value != null && !value.isEmpty()) {
                query.add(name + "=" + URLEncoder.encode(value, StandardCharsets.US_ASCII));
            }
        });
        return query.toString();
    }

    public static String hashAllFields(Map<String, String> fields) {
        return hmacSHA512(VNP_HASH_SECRET, encodeFields(fields));
    }

    private static String amount(BigDecimal value) {
        return value.movePointRight(2).toBigIntegerExact().toString();
    }

    public static String paymentUrl(String reference, BigDecimal total, String info, String returnUrl, String ip, LocalDateTime deadline) {
        LocalDateTime now = LocalDateTime.now(ZONE);
        Map<String, String> fields = new HashMap<>();
        fields.put("vnp_Version", VNP_VERSION);
        fields.put("vnp_Command", VNP_COMMAND);
        fields.put("vnp_TmnCode", VNP_TMN_CODE);
        fields.put("vnp_Amount", amount(total));
        fields.put("vnp_CurrCode", "VND");
        fields.put("vnp_TxnRef", reference);
        fields.put("vnp_OrderInfo", info);
        fields.put("vnp_OrderType", VNP_ORDER_TYPE);
        fields.put("vnp_Locale", "vn");
        fields.put("vnp_ReturnUrl", returnUrl);
        fields.put("vnp_IpAddr", ip.contains(":") ? "127.0.0.1" : ip);
        fields.put("vnp_CreateDate", now.format(DATE));
        fields.put("vnp_ExpireDate", (deadline != null && deadline.isBefore(now.plusMinutes(15)) ? deadline : now.plusMinutes(15)).format(DATE));
        String query = encodeFields(fields);
        return VNP_PAY_URL + "?" + query + "&vnp_SecureHash=" + hmacSHA512(VNP_HASH_SECRET, query);
    }

    // Payments requires a booking_id. Bind device references to the order and its original amount instead.
    public static String deviceReference(int id, String code, BigDecimal total) {
        String prefix = "DEV" + id + "X" + LocalDateTime.now(ZONE).format(DATE);
        return prefix + "X" + deviceSignature(prefix, code, total);
    }

    private static String deviceSignature(String prefix, String code, BigDecimal total) {
        return hmacSHA512(VNP_HASH_SECRET, "DEVICE|" + prefix + "|" + code + "|" + amount(total)).substring(0, 32);
    }

    private static boolean matches(String expected, String actual) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), actual.getBytes(StandardCharsets.US_ASCII));
    }

    public record Callback(String reference, String scaledAmount, boolean successful, String transactionNo) {
        public boolean matchesAmount(BigDecimal total) {
            return amount(total).equals(scaledAmount);
        }

        public boolean matchesDevice(String code, BigDecimal total) {
            int separator = reference.lastIndexOf('X');
            return matches(deviceSignature(reference.substring(0, separator), code, total), reference.substring(separator + 1));
        }
    }

    /** Return and IPN must both be authenticated before looking up or changing an order. */
    public static Callback verifyCallback(Map<String, String[]> parameters) {
        Map<String, String> fields = new HashMap<>();
        for (var entry : parameters.entrySet()) {
            if (entry.getValue().length != 1 || !entry.getKey().matches("vnp_[a-zA-Z0-9_]+")) return null;
            fields.put(entry.getKey(), entry.getValue()[0]);
        }
        String signature = fields.remove("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");
        if (signature == null || !matches(hashAllFields(fields), signature.toLowerCase(Locale.ROOT))
                || !VNP_TMN_CODE.equals(fields.get("vnp_TmnCode"))) return null;

        String response = fields.getOrDefault("vnp_ResponseCode", "");
        String status = fields.getOrDefault("vnp_TransactionStatus", "");
        if (!response.matches("[0-9]{2}") || !status.matches("[0-9]{2}")) return null;
        return new Callback(fields.getOrDefault("vnp_TxnRef", ""), fields.get("vnp_Amount"),
                "00".equals(response) && "00".equals(status), fields.getOrDefault("vnp_TransactionNo", ""));
    }
}
