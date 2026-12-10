package com.carenest.health.service;

import com.carenest.health.dao.HealthDailyLogDAO;
import com.carenest.health.dto.CareRecipientOptionDTO;
import com.carenest.health.dto.HealthDailyLogDTO;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Nghiep vu nhat ky sinh hoat: kiem tra du lieu va gioi han theo ho so duoc phep. */
public class HealthDailyLogService {
    private static final Set<String> CONDITION_LEVELS = Set.of("GOOD", "FAIR", "POOR");
    private static final Set<String> ACTIVITIES = Set.of("ACTIVE", "LIGHT", "LIMITED");
    private static final Set<String> MOODS = Set.of("HAPPY", "CALM", "LOW", "ANXIOUS");
    private final HealthDailyLogDAO dao = new HealthDailyLogDAO();

    public List<CareRecipientOptionDTO> findRecipients(int userId, String role) throws SQLException {
        requireCustomer(role);
        return dao.findAccessibleRecipients(userId, role);
    }

    public List<HealthDailyLogDTO> findLogs(int recipientId, int userId, String role) throws SQLException {
        requireCustomer(role);
        return dao.findLogs(recipientId, userId, role);
    }

    public boolean save(HealthDailyLogDTO log, int userId, String role) throws SQLException {
        requireElderly(role);
        if (log.getRecipientId() < 1 || log.getLogDate() == null || log.getLogDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Ngày ghi hoặc hồ sơ chưa hợp lệ.");
        }
        if (!allowed(CONDITION_LEVELS, log.getSleepQuality())
                || !allowed(CONDITION_LEVELS, log.getAppetite())
                || !allowed(ACTIVITIES, log.getActivityLevel())
                || !allowed(MOODS, log.getMood())) {
            throw new IllegalArgumentException("Vui lòng chọn đầy đủ tình trạng trong ngày.");
        }
        if (length(log.getSymptoms()) > 1000 || length(log.getNote()) > 2000) {
            throw new IllegalArgumentException("Triệu chứng tối đa 1000 ký tự, ghi chú tối đa 2000 ký tự.");
        }
        return dao.save(log, userId, role);
    }

    private void requireCustomer(String role) {
        if (!"ELDERLY".equalsIgnoreCase(role) && !"FAMILY".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Nhật ký chỉ dành cho tài khoản người cao tuổi và người thân.");
        }
    }

    private void requireElderly(String role) {
        if (!"ELDERLY".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Chỉ người cao tuổi được ghi các chỉ số sinh hoạt.");
        }
    }

    private boolean allowed(Set<String> values, String value) {
        return value != null && values.contains(value);
    }

    private int length(String value) { return value == null ? 0 : value.length(); }
}
