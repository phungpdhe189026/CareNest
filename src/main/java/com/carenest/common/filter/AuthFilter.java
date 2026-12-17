package com.carenest.common.filter;

import com.carenest.auth.dao.AuthDAO;
import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.common.entity.User;
import com.carenest.common.util.RememberMeUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;

/**
 * Centralized 3-layer static RBAC security filter.
 * - Allows only explicitly whitelisted public routes.
 * - Enforces authentication and active/unblocked account verification.
 * - Enforces role-based prefix authorization and anti-cache headers after logout.
 */
@WebFilter("/*")
public class AuthFilter implements Filter {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "", "/", "/home", "/login", "/login-otp", "/register",
            "/forgot-password", "/verify-otp", "/reset-password",
            "/api/iot-telemetry", "/payment/vnpay/return", "/payment/vnpay/ipn",
            "/payment/vnpay/device/return", "/payment/vnpay/device/ipn"
    );

    private static final Map<String, Set<String>> ROLE_PREFIX_RULES = Map.of(
            "/elderly/", Set.of("ELDERLY"),
            "/family/", Set.of("FAMILY"),
            "/customer/", Set.of("ELDERLY", "FAMILY"),
            "/caregiver/", Set.of("CAREGIVER"),
            "/staff/", Set.of("STAFF"),
            "/manager/", Set.of("MANAGER"),
            "/admin/", Set.of("ADMIN")
    );

    private final AuthDAO authDAO = new AuthDAO();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        req.setCharacterEncoding("UTF-8");

        String contextPath = req.getContextPath();
        String uri = req.getRequestURI();
        String path = uri.substring(contextPath.length());
        // Let Tomcat serve static files byte-for-byte without transcoding them.
        if (!path.startsWith("/assets/")) {
            res.setCharacterEncoding("UTF-8");
        }

        HttpSession session = req.getSession(false);
        UserSessionDTO currentUser = session != null
                ? (UserSessionDTO) session.getAttribute("currentUser")
                : null;

        if (currentUser == null) {
            RememberMeUtil.RememberToken rememberToken = RememberMeUtil.parseVerifiedCookie(req);
            if (rememberToken != null) {
                try {
                    User rememberedUser = authDAO.findById(rememberToken.userId());
                    if (rememberedUser != null
                            && !rememberedUser.isBlocked()
                            && "ACTIVE".equals(rememberedUser.getStatus())
                            && RememberMeUtil.matchesPasswordVersion(rememberToken, rememberedUser.getPasswordHash())) {
                        currentUser = UserSessionDTO.fromEntity(rememberedUser);
                        session = req.getSession(true);
                        session.setAttribute("currentUser", currentUser);
                        session.setAttribute("easyMode", currentUser.isEasyMode());
                    } else {
                        RememberMeUtil.clearCookie(req, res);
                    }
                } catch (SQLException ignored) {
                }
            } else if (RememberMeUtil.hasCookie(req)) {
                RememberMeUtil.clearCookie(req, res);
            }
        }

        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Prevent browser back-button caching on authenticated/private pages
        res.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);

        if (currentUser == null) {
            saveSafeRedirectTarget(req, path);
            res.sendRedirect(contextPath + "/login");
            return;
        }

        // Re-verify account is still active and unblocked in DB
        try {
            User freshUser = authDAO.findById(currentUser.getUserId());
            if (freshUser == null || freshUser.isBlocked() || !"ACTIVE".equals(freshUser.getStatus())) {
                if (session != null) {
                    session.invalidate();
                }
                RememberMeUtil.clearCookie(req, res);
                res.sendRedirect(contextPath + "/login?error=blocked");
                return;
            }
            UserSessionDTO refreshed = UserSessionDTO.fromEntity(freshUser);
            session.setAttribute("currentUser", refreshed);
            session.setAttribute("easyMode", refreshed.isEasyMode());
            currentUser = refreshed;
        } catch (SQLException e) {
            throw new ServletException("Unable to verify user session status", e);
        }

        // Enforce role authorization on protected prefixes
        Set<String> allowedRoles = findAllowedRolesForPrefix(path);
        if (allowedRoles != null && !allowedRoles.contains(currentUser.getRole())) {
            res.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.setAttribute("requestedPath", path);
            req.getRequestDispatcher("/WEB-INF/views/common/403.jsp").forward(req, res);
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isPublicPath(String path) {
        if (PUBLIC_PATHS.contains(path)) {
            return true;
        }
        return path.startsWith("/assets/");
    }

    private Set<String> findAllowedRolesForPrefix(String path) {
        for (Map.Entry<String, Set<String>> entry : ROLE_PREFIX_RULES.entrySet()) {
            if (path.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private void saveSafeRedirectTarget(HttpServletRequest req, String path) {
        if (!"GET".equalsIgnoreCase(req.getMethod())) {
            return;
        }
        if (path == null || !path.startsWith("/") || path.startsWith("//")
                || path.contains("\r") || path.contains("\n") || "/logout".equals(path)) {
            return;
        }
        String query = req.getQueryString();
        String target = (query != null && !query.isBlank()) ? (path + "?" + query) : path;
        req.getSession(true).setAttribute("postLoginRedirect", target);
    }
}
