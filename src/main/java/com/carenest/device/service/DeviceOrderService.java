package com.carenest.device.service;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.device.dao.DeviceOrderDAO;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/** Validates device input and permissions; pricing and inventory are authoritative in the DAO. */
public class DeviceOrderService {
    public static final int MAX_IMPORT_QUANTITY = 1000;
    private final DeviceOrderDAO dao = new DeviceOrderDAO();

    public boolean isStaff(UserSessionDTO user) {
        return user != null && "STAFF".equals(user.getRole());
    }

    public boolean isCustomer(UserSessionDTO user) {
        return user != null && ("ELDERLY".equals(user.getRole()) || "FAMILY".equals(user.getRole()));
    }

    public Map<String, Object> getProduct() throws SQLException { return dao.getProduct(); }

    public List<Map<String, Object>> getInventory(UserSessionDTO user) throws SQLException {
        require(isStaff(user));
        return dao.getInventory();
    }

    public List<Map<String, Object>> getOrders(UserSessionDTO user) throws SQLException {
        require(isStaff(user) || isCustomer(user));
        return dao.getOrders(isStaff(user) ? null : user.getUserId());
    }

    public Map<String, Object> getCustomerOrder(UserSessionDTO user, int id) throws SQLException {
        require(isCustomer(user));
        Map<String, Object> order = dao.getOrder(id);
        if (order == null || ((Number) order.get("customer_id")).intValue() != user.getUserId()) return null;
        return order;
    }

    public int createOrder(UserSessionDTO user, String name, String phone, String address, String note, String method) throws SQLException {
        require(isCustomer(user));
        // Gateway support requires the separately proposed schema change. Never disguise it as BANK_TRANSFER.
        if (!"COD".equals(method)) throw new IllegalArgumentException("Hiện chỉ hỗ trợ thanh toán khi nhận hàng (COD).");
        String validPhone = required(phone, 20, "Số điện thoại");
        if (!validPhone.matches("\\+?[0-9][0-9 .()-]{7,19}")) throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        return dao.createOrder(user.getUserId(), required(name, 100, "Tên người nhận"), validPhone,
                required(address, 255, "Địa chỉ"), optional(note, 2000, "Ghi chú"), method);
    }

    public int importDevices(UserSessionDTO user, String quantityText, String name, String model,
                             String priceText, String dateText, String notes) throws SQLException {
        require(isStaff(user));
        int quantity;
        try {
            quantity = Integer.parseInt(quantityText == null ? "" : quantityText.trim());
            if (quantity < 1 || quantity > MAX_IMPORT_QUANTITY) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Số lượng nhập phải là số nguyên từ 1 đến " + MAX_IMPORT_QUANTITY + ".");
        }
        BigDecimal price;
        LocalDate date;
        try {
            price = new BigDecimal(priceText == null ? "" : priceText.trim());
            if (price.signum() <= 0 || price.scale() > 2 || price.compareTo(new BigDecimal("9999999999.99")) > 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Giá bán phải lớn hơn 0, tối đa 9.999.999.999,99 VNĐ và có tối đa 2 số thập phân.");
        }
        try {
            date = LocalDate.parse(dateText == null ? "" : dateText);
            if (date.isAfter(LocalDate.now())) throw new DateTimeParseException("Future date", dateText, 0);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Ngày nhập kho không hợp lệ hoặc nằm trong tương lai.");
        }
        dao.importDevices(user.getUserId(), quantity,
                required(name, 100, "Tên thiết bị"), required(model, 100, "Model"), price, date, optional(notes, 2000, "Ghi chú"));
        return quantity;
    }

    public void transition(UserSessionDTO user, int id, String action, boolean acknowledged) throws SQLException {
        require(isStaff(user) || isCustomer(user));
        if (("receive_cod".equals(action) || "refund".equals(action) || "complete".equals(action)) && !acknowledged) {
            throw new IllegalArgumentException("Cần xác nhận đã thực hiện thao tác thực tế trước khi cập nhật.");
        }
        dao.transition(id, user.getUserId(), isStaff(user), action == null ? "" : action);
    }

    private static void require(boolean allowed) {
        if (!allowed) throw new SecurityException("Không có quyền thao tác đơn thiết bị.");
    }

    private static String required(String value, int max, String label) {
        String text = optional(value, max, label);
        if (text.isEmpty()) throw new IllegalArgumentException(label + " không được để trống.");
        return text;
    }

    private static String optional(String value, int max, String label) {
        String text = value == null ? "" : value.trim();
        if (text.length() > max) throw new IllegalArgumentException(label + " vượt quá " + max + " ký tự.");
        return text;
    }
}
