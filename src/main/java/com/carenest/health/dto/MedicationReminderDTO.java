package com.carenest.health.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO mang dữ liệu lịch thuốc giữa form JSP, Controller, Service và DAO.
 * Đây là đối tượng truyền dữ liệu, không chứa truy vấn SQL hay quy tắc nghiệp vụ.
 */
public class MedicationReminderDTO {
    // Khóa chính của lời nhắc; bằng 0 khi đang tạo lời nhắc mới.
    private int reminderId;
    // Hồ sơ người được nhắc uống thuốc.
    private int recipientId;
    // Tên hồ sơ để giao diện hiển thị người đang được chọn.
    private String recipientName;
    // Thông tin thuốc, liều dùng và thời điểm nhắc.
    private String medicationName;
    private String dosageInstruction;
    private LocalTime reminderTime;
    // Khoảng ngày áp dụng; endDate có thể null nếu không đặt ngày kết thúc.
    private LocalDate startDate;
    private LocalDate endDate;
    // Ghi chú tùy chọn, trạng thái liều hôm nay và cờ lịch chưa bắt đầu.
    private String note;
    private String todayStatus;
    private boolean startsLater;

    public int getReminderId() { return reminderId; }
    public void setReminderId(int reminderId) { this.reminderId = reminderId; }
    public int getRecipientId() { return recipientId; }
    public void setRecipientId(int recipientId) { this.recipientId = recipientId; }
    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public String getMedicationName() { return medicationName; }
    public void setMedicationName(String medicationName) { this.medicationName = medicationName; }
    public String getDosageInstruction() { return dosageInstruction; }
    public void setDosageInstruction(String dosageInstruction) { this.dosageInstruction = dosageInstruction; }
    public LocalTime getReminderTime() { return reminderTime; }
    public void setReminderTime(LocalTime reminderTime) { this.reminderTime = reminderTime; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getTodayStatus() { return todayStatus; }
    public void setTodayStatus(String todayStatus) { this.todayStatus = todayStatus; }
    public boolean isStartsLater() { return startsLater; }
    public void setStartsLater(boolean startsLater) { this.startsLater = startsLater; }
}
