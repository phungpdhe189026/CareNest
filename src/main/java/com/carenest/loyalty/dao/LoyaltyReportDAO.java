package com.carenest.loyalty.dao;

import com.carenest.common.util.Pagination;
import java.sql.*;
import java.util.*;
import static com.carenest.loyalty.dao.LoyaltyDAO.*;

public class LoyaltyReportDAO {

    public record Page(List<Map<String, Object>> entries, Pagination pagination) {

    }

    public Map<String, Object> overview(Connection c) throws SQLException {
        return rows(c, """
            SELECT COUNT(*) customers, COALESCE(SUM(loyalty_points),0) circulating,
              (SELECT COALESCE(SUM(points_change),0) FROM LoyaltyTransactions WHERE transaction_type='EARN') earned,
              (SELECT COALESCE(-SUM(points_change),0) FROM LoyaltyTransactions WHERE transaction_type='REDEEM') redeemed
            FROM Users WHERE role IN ('ELDERLY','FAMILY') AND loyalty_points>0
            """).get(0);
    }

    public Page page(Connection c, boolean history, String search, String role, String type,
            String source, int userId, int number) throws SQLException {
        String select = history ? """
            SELECT t.transaction_id,u.full_name,u.user_id,t.transaction_type,t.points_change,t.balance_after,
                   t.amount_value, t.description, DATE_FORMAT(t.created_at,'%d/%m/%Y %H:%i') event_time,
                   IF(t.booking_id IS NULL,'Thiết bị','Dịch vụ') source_name, COALESCE(b.booking_code,d.order_code) code
            """ : """
            SELECT u.user_id,u.full_name,u.phone,u.role,u.loyalty_points,
              (SELECT COALESCE(SUM(points_change),0) FROM LoyaltyTransactions t
               WHERE t.user_id=u.user_id AND transaction_type='EARN') earned,
              (SELECT COALESCE(-SUM(points_change),0) FROM LoyaltyTransactions t
               WHERE t.user_id=u.user_id AND transaction_type='REDEEM') redeemed
            """;
        String from = history ? """
            FROM LoyaltyTransactions t JOIN Users u ON u.user_id=t.user_id
            LEFT JOIN Bookings b ON t.booking_id=b.booking_id
            LEFT JOIN DeviceOrders d ON t.device_order_id=d.device_order_id
            """ : " FROM Users u ";
        from += " WHERE u.role IN ('ELDERLY','FAMILY')";
        var args = new ArrayList<Object>();
        if (!search.isBlank()) {
            from += " AND (LOCATE(?,u.full_name)>0 OR LOCATE(?,u.phone)>0";
            args.add(search);
            args.add(search);
            if (history) {
                from += " OR LOCATE(?,COALESCE(b.booking_code,d.order_code))>0";
                args.add(search);
            }
            from += ")";
        }
        if (!role.isEmpty()) {
            from += " AND u.role=?";
            args.add(role);
        }
        if (history && userId > 0) {
            from += " AND u.user_id=?";
            args.add(userId);
        }
        if (history && !type.isEmpty()) {
            from += " AND t.transaction_type=?";
            args.add(type);
        }
        if (history && !source.isEmpty()) {
            from += "BOOKING".equals(source) ? " AND t.booking_id IS NOT NULL" : " AND t.device_order_id IS NOT NULL";
        }
        var pagination = new Pagination(number, scalar(c, "SELECT COUNT(*) " + from, args.toArray()));
        String sort = history ? "t.transaction_id" : "u.user_id";
        args.add(Pagination.PAGE_SIZE);
        args.add(pagination.getOffset());
        return new Page(rows(c, select + from + " ORDER BY " + sort + " DESC LIMIT ? OFFSET ?", args.toArray()), pagination);
    }
}
