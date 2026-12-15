package com.carenest.health.dto;

import com.carenest.common.entity.CareRecipient;
import java.io.Serializable;

/**
 * DTO rút gọn dùng trong danh sách chọn hồ sơ, ví dụ màn lịch nhắc thuốc.
 * Chỉ gửi ID, tên và quyền thao tác; không đưa toàn bộ thông tin sức khỏe lên form chọn.
 */
public class CareRecipientOptionDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    // ID hồ sơ trong bảng CareRecipients.
    private int recipientId;
    // Tên người được chăm sóc hiển thị cho người dùng.
    private String fullName;
    // true nếu người đang đăng nhập được phép tạo/sửa/tắt lịch của hồ sơ này.
    private boolean manageable;

    // Tạo lựa chọn từ entity nhưng chỉ sao chép dữ liệu tối thiểu cần trên giao diện.
    public static CareRecipientOptionDTO fromEntity(CareRecipient entity) {
        CareRecipientOptionDTO dto = new CareRecipientOptionDTO();
        dto.setRecipientId(entity.getRecipientId());
        dto.setFullName(entity.getFullName());
        return dto;
    }

    public int getRecipientId() { return recipientId; }
    public void setRecipientId(int recipientId) { this.recipientId = recipientId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public boolean isManageable() { return manageable; }
    public void setManageable(boolean manageable) { this.manageable = manageable; }
}
