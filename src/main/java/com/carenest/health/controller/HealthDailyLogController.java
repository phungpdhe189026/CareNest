package com.carenest.health.controller;

import com.carenest.auth.dto.UserSessionDTO;
import com.carenest.health.dto.CareRecipientOptionDTO;
import com.carenest.health.dto.HealthDailyLogDTO;
import com.carenest.health.dto.HealthDailyNoteDTO;
import com.carenest.health.service.HealthDailyNoteService;
import com.carenest.health.service.HealthDailyLogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Controller cho trang nhat ky sinh hoat, dung chung cho FAMILY va ELDERLY. */
@WebServlet(name = "HealthDailyLogController", urlPatterns = "/customer/health-diary")
public class HealthDailyLogController extends HttpServlet {
    private static final String VIEW = "/WEB-INF/views/customer/health-diary.jsp";
    private final HealthDailyLogService service = new HealthDailyLogService();
    private final HealthDailyNoteService noteService = new HealthDailyNoteService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        try {
            List<CareRecipientOptionDTO> recipients = service.findRecipients(user.getUserId(), user.getRole());
            request.setAttribute("recipients", recipients);
            request.setAttribute("today", LocalDate.now());
            request.setAttribute("isElderly", "ELDERLY".equalsIgnoreCase(user.getRole()));
            if (!recipients.isEmpty()) {
                int recipientId = selectedRecipientId(request, recipients);
                request.setAttribute("selectedRecipientId", recipientId);
                request.setAttribute("logs", service.findLogs(recipientId, user.getUserId(), user.getRole()));
                if ("FAMILY".equalsIgnoreCase(user.getRole())) {
                    request.setAttribute("familyNotes", noteService.findForFamily(
                            recipientId, user.getUserId(), user.getRole()));
                } else {
                    request.setAttribute("sharedNotes", noteService.findVisibleForElderly(
                            recipientId, user.getUserId(), user.getRole()));
                }
            }
            request.getRequestDispatcher(VIEW).forward(request, response);
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (SQLException | IllegalArgumentException e) {
            throw new ServletException("Unable to load health daily log", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        UserSessionDTO user = currentUser(request, response);
        if (user == null) return;
        try {
            String action = request.getParameter("action");
            if ("FAMILY".equalsIgnoreCase(user.getRole())) {
                handleFamilyNote(request, response, user, action);
                return;
            }
            if (!"ELDERLY".equalsIgnoreCase(user.getRole()) || !"saveDiary".equals(action)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            HealthDailyLogDTO log = new HealthDailyLogDTO();
            log.setRecipientId(Integer.parseInt(request.getParameter("recipientId")));
            log.setLogDate(LocalDate.parse(request.getParameter("logDate")));
            log.setSleepQuality(request.getParameter("sleepQuality"));
            log.setAppetite(request.getParameter("appetite"));
            log.setActivityLevel(request.getParameter("activityLevel"));
            log.setMood(request.getParameter("mood"));
            log.setSymptoms(clean(request.getParameter("symptoms")));
            log.setNote(clean(request.getParameter("note")));
            boolean saved = service.save(log, user.getUserId(), user.getRole());
            String result = saved ? "saved" : "profile";
            response.sendRedirect(request.getContextPath() + "/customer/health-diary?recipientId="
                    + log.getRecipientId() + "&result=" + result);
        } catch (DateTimeParseException | NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/customer/health-diary?error=invalid");
        } catch (IllegalArgumentException e) {
            response.sendRedirect(request.getContextPath() + "/customer/health-diary?recipientId="
                    + safeRecipientId(request) + "&error=invalid");
        } catch (SQLException e) {
            throw new ServletException("Unable to save health daily log", e);
        }
    }

    /** Nguoi than chi duoc ghi chu va bat/tat quyen cho nguoi cao tuoi xem. */
    private void handleFamilyNote(HttpServletRequest request, HttpServletResponse response,
            UserSessionDTO user, String action) throws IOException, SQLException {
        int recipientId = Integer.parseInt(request.getParameter("recipientId"));
        if ("saveNote".equals(action)) {
            HealthDailyNoteDTO note = new HealthDailyNoteDTO();
            note.setRecipientId(recipientId);
            note.setNoteDate(LocalDate.parse(request.getParameter("noteDate")));
            note.setNoteText(clean(request.getParameter("noteText")));
            note.setVisibleToElderly("on".equals(request.getParameter("visibleToElderly")));
            boolean saved = noteService.saveForFamily(note, user.getUserId(), user.getRole());
            redirectResult(request, response, recipientId, saved ? "noteSaved" : "profile");
            return;
        }
        if ("toggleNote".equals(action)) {
            int noteId = Integer.parseInt(request.getParameter("noteId"));
            boolean visible = "true".equals(request.getParameter("visibleToElderly"));
            boolean changed = noteService.setVisibility(noteId, recipientId, user.getUserId(), user.getRole(), visible);
            redirectResult(request, response, recipientId, changed ? "visibilityChanged" : "profile");
            return;
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    private void redirectResult(HttpServletRequest request, HttpServletResponse response,
            int recipientId, String result) throws IOException {
        response.sendRedirect(request.getContextPath() + "/customer/health-diary?recipientId="
                + recipientId + "&result=" + result);
    }

    private int selectedRecipientId(HttpServletRequest request, List<CareRecipientOptionDTO> recipients) {
        String rawId = request.getParameter("recipientId");
        if (rawId == null || rawId.isBlank()) return recipients.get(0).getRecipientId();
        int recipientId = Integer.parseInt(rawId);
        boolean accessible = recipients.stream().anyMatch(r -> r.getRecipientId() == recipientId);
        if (!accessible) throw new NumberFormatException("Profile is not accessible");
        return recipientId;
    }

    private UserSessionDTO currentUser(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object value = request.getSession(false) == null ? null
                : request.getSession(false).getAttribute("currentUser");
        if (value instanceof UserSessionDTO user) return user;
        response.sendRedirect(request.getContextPath() + "/login");
        return null;
    }

    private String clean(String value) { return value == null ? "" : value.trim(); }

    private String safeRecipientId(HttpServletRequest request) {
        String value = request.getParameter("recipientId");
        return value != null && value.matches("[0-9]{1,10}") ? value : "";
    }
}
