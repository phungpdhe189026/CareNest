package com.carenest.common.util;

import com.carenest.auth.dto.UserSessionDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Arrays;

/**
 * Shared authentication and role-based access control (RBAC) helper for controllers.
 */
public final class AuthUtil {

    private AuthUtil() {
    }

    public static UserSessionDTO getSessionUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null ? (UserSessionDTO) session.getAttribute("currentUser") : null;
    }

    /**
     * Ensures the user is logged in and has one of the allowed roles.
     * Redirects to /login if unauthenticated, or sends 403 Forbidden if unauthorized.
     *
     * @return the authenticated {@link UserSessionDTO}, or {@code null} if the response was already handled.
     */
    public static UserSessionDTO requireRole(HttpServletRequest request, HttpServletResponse response,
                                             String... allowedRoles) throws IOException {
        UserSessionDTO user = getSessionUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return null;
        }
        if (allowedRoles != null && allowedRoles.length > 0) {
            String userRole = user.getRole();
            boolean authorized = userRole != null && Arrays.stream(allowedRoles)
                    .anyMatch(role -> role.equalsIgnoreCase(userRole));
            if (!authorized) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return null;
            }
        }
        return user;
    }
}
