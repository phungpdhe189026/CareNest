package com.carenest.loyalty.controller;

import com.carenest.common.DbContext;
import com.carenest.common.util.PasswordUtil;
import com.carenest.loyalty.dao.LoyaltyDAO;
import com.carenest.loyalty.service.LoyaltyService;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.util.UUID;
import java.time.format.DateTimeFormatter;
import com.carenest.payment.dao.PaymentDAO;

public final class LoyaltyView {

    private LoyaltyView() {
    }

    public static void load(HttpServletRequest req, int user, Integer booking) throws SQLException {
        try (var c = DbContext.getConnection()) {
            var rules = LoyaltyService.rules(c, false);
            int earnUnit = rules.unit();
            if (booking != null) {
                var until = PaymentDAO.pendingUntil(c, booking);
                if (until != null) {
                    req.setAttribute("pendingUntil", until.format(DateTimeFormatter.ofPattern("HH:mm:ss dd/MM")));
                }
                if (!LoyaltyDAO.rows(c, "SELECT booking_id FROM Bookings WHERE booking_id=? AND payment_deadline_at<=NOW()", booking).isEmpty()) {
                    req.setAttribute("paymentExpired", true);
                    return;
                }
                var orders = LoyaltyDAO.rows(c, "SELECT loyalty_unit,points_used,points_discount,expected_points FROM Bookings "
                        + "WHERE booking_id=? AND payer_user_id=?", booking, user);
                if (orders.isEmpty() || orders.get(0).get("loyalty_unit") == null) {
                    return;
                }
                var row = orders.get(0);
                earnUnit = (int) row.get("loyalty_unit");
                if (earnUnit == 0) {
                    return;
                }
                if ((int) row.get("points_used") > 0 || rules.enabled() == 0 || until != null) {
                    req.setAttribute("lockedPoints", row);
                    return;
                }
            }
            req.setAttribute("earnUnit", earnUnit);
            req.setAttribute("loyalty", rules.display(LoyaltyDAO.balance(c, user, false)));
            var session = req.getSession();
            if (session.getAttribute("pointsToken") == null) {
                session.setAttribute("pointsToken", UUID.randomUUID().toString());
            }
        }
    }

    public static LoyaltyService.Choice choice(HttpServletRequest req, int user) {
        if (!"yes".equals(req.getParameter("usePoints"))) {
            return new LoyaltyService.Choice(user, 0, 0);
        }
        if (!PasswordUtil.slowEquals((String) req.getSession().getAttribute("pointsToken"), req.getParameter("pointsToken"))) {
            throw LoyaltyService.invalid();
        }
        try {
            int points = Integer.parseInt(req.getParameter("points"));
            if (points <= 0) {
                throw LoyaltyService.invalid();
            }
            return new LoyaltyService.Choice(user, points, Long.parseLong(req.getParameter("discount")));
        } catch (NumberFormatException e) {
            throw LoyaltyService.invalid();
        }
    }
}
