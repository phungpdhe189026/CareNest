package com.carenest.common.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Signed Remember-Me cookie helper so opt-in login persists safely across server restarts/redeploys.
 * Token format: base64url(userId:expiresAtEpochSec:pwTag).base64url(HmacSHA256(payload))
 */
public final class RememberMeUtil {

    public static final int MAX_AGE_SECONDS = 7 * 24 * 60 * 60; // 7 days
    public static final int PREF_MAX_AGE_SECONDS = 30 * 24 * 60 * 60; // 30 days
    private static final String COOKIE_NAME = "CARENEST_REMEMBER";
    private static final String PREF_COOKIE_NAME = "CARENEST_REMEMBER_PREF";
    private static final String SECRET = System.getenv("CARENEST_REMEMBER_SECRET") != null
            ? System.getenv("CARENEST_REMEMBER_SECRET")
            : "CareNest_Dev_RememberMe_Secret_2026";

    public record RememberToken(int userId, long expiresAtEpochSec, String passwordTag) {
    }

    private RememberMeUtil() {
    }

    public static void setCookie(HttpServletRequest req, HttpServletResponse res, int userId, String passwordHash) {
        long expiresAt = Instant.now().getEpochSecond() + MAX_AGE_SECONDS;
        String cookieValue = createTokenValue(userId, passwordHash, expiresAt);
        Cookie cookie = buildCookie(req, cookieValue, MAX_AGE_SECONDS);
        res.addCookie(cookie);
    }

    public static void clearCookie(HttpServletRequest req, HttpServletResponse res) {
        res.addCookie(buildCookie(req, "", 0));
    }

    /**
     * Saves the user's explicit Remember-Me checkbox preference across logouts and revisits.
     */
    public static void setRememberPreference(HttpServletRequest req, HttpServletResponse res, boolean remember) {
        res.addCookie(buildCookie(req, PREF_COOKIE_NAME, remember ? "1" : "0", PREF_MAX_AGE_SECONDS));
    }

    /**
     * Returns whether the last explicit login choice opted in to Remember-Me.
     */
    public static boolean readRememberPreference(HttpServletRequest req) {
        return "1".equals(findCookieValue(req, PREF_COOKIE_NAME));
    }

    public static boolean hasCookie(HttpServletRequest req) {
        return findCookieValue(req) != null;
    }

    /**
     * Parses and cryptographically validates the Remember-Me cookie value and expiration time.
     *
     * @return verified {@link RememberToken}, or {@code null} if missing, malformed, tampered, or expired
     */
    public static RememberToken parseVerifiedCookie(HttpServletRequest req) {
        return verifyTokenValue(findCookieValue(req), Instant.now().getEpochSecond());
    }

    public static boolean matchesPasswordVersion(RememberToken token, String currentPasswordHash) {
        if (token == null || currentPasswordHash == null || currentPasswordHash.isBlank()) {
            return false;
        }
        String expectedTag = computePasswordTag(currentPasswordHash);
        return MessageDigest.isEqual(
                expectedTag.getBytes(StandardCharsets.UTF_8),
                token.passwordTag().getBytes(StandardCharsets.UTF_8));
    }

    static String createTokenValue(int userId, String passwordHash, long expiresAtEpochSec) {
        String payload = userId + ":" + expiresAtEpochSec + ":" + computePasswordTag(passwordHash);
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String sig = sign(encodedPayload);
        return encodedPayload + "." + sig;
    }

    static RememberToken verifyTokenValue(String rawValue, long nowEpochSec) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        String[] parts = rawValue.split("\\.", 2);
        if (parts.length != 2) {
            return null;
        }
        String expectedSig = sign(parts[0]);
        if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String[] fields = decoded.split(":", 3);
            if (fields.length != 3) {
                return null;
            }
            int userId = Integer.parseInt(fields[0]);
            long expiresAt = Long.parseLong(fields[1]);
            String pwTag = fields[2];
            if (userId <= 0 || pwTag.isEmpty() || nowEpochSec > expiresAt) {
                return null;
            }
            return new RememberToken(userId, expiresAt, pwTag);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Cookie buildCookie(HttpServletRequest req, String value, int maxAgeSeconds) {
        return buildCookie(req, COOKIE_NAME, value, maxAgeSeconds);
    }

    private static Cookie buildCookie(HttpServletRequest req, String cookieName, String value, int maxAgeSeconds) {
        Cookie cookie = new Cookie(cookieName, value);
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setAttribute("SameSite", "Lax");
        if (req.isSecure()) {
            cookie.setSecure(true);
        }
        String ctx = req.getContextPath();
        cookie.setPath((ctx == null || ctx.isEmpty()) ? "/" : ctx);
        return cookie;
    }

    private static String findCookieValue(HttpServletRequest req) {
        return findCookieValue(req, COOKIE_NAME);
    }

    private static String findCookieValue(HttpServletRequest req, String cookieName) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (cookieName.equals(c.getName()) && c.getValue() != null && !c.getValue().isEmpty()) {
                return c.getValue();
            }
        }
        return null;
    }

    private static String computePasswordTag(String passwordHash) {
        String source = passwordHash != null ? passwordHash : "";
        String fullSig = sign("pw:" + source);
        return fullSig.substring(0, Math.min(16, fullSig.length()));
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign remember-me token", e);
        }
    }
}
