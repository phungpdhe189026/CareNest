package com.carenest.health.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Ghi chu rieng cua FAMILY va trang thai chia se cho nguoi cao tuoi. */
public class HealthDailyNoteDTO {
    private int noteId;
    private int recipientId;
    private LocalDate noteDate;
    private String noteText;
    private boolean visibleToElderly;
    private String familyName;
    private LocalDateTime updatedAt;

    public int getNoteId() { return noteId; }
    public void setNoteId(int noteId) { this.noteId = noteId; }
    public int getRecipientId() { return recipientId; }
    public void setRecipientId(int recipientId) { this.recipientId = recipientId; }
    public LocalDate getNoteDate() { return noteDate; }
    public void setNoteDate(LocalDate noteDate) { this.noteDate = noteDate; }
    public String getNoteText() { return noteText; }
    public void setNoteText(String noteText) { this.noteText = noteText; }
    public boolean isVisibleToElderly() { return visibleToElderly; }
    public void setVisibleToElderly(boolean visibleToElderly) { this.visibleToElderly = visibleToElderly; }
    public String getFamilyName() { return familyName; }
    public void setFamilyName(String familyName) { this.familyName = familyName; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
