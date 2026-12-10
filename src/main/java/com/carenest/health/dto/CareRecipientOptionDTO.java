package com.carenest.health.dto;

import com.carenest.common.entity.CareRecipient;
import java.io.Serializable;

/** DTO rút gọn cho danh sách hồ sơ người được chăm sóc trong form UC-06. */
public class CareRecipientOptionDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private int recipientId;
    private String fullName;

    // Chỉ đưa ID và tên sang giao diện; không gửi toàn bộ entity hồ sơ sức khỏe.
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
}
