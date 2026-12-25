package com.carenest.management.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;

/** One-time messages scoped to the tab that submitted the form. */
enum EmployeeFeedback {
    STAFF, CAREGIVER;

    void success(HttpServletRequest request, String message) {
        set(request, "employeeSuccess", message, Map.of());
    }

    void error(HttpServletRequest request, String message) {
        set(request, "employeeError", message, Map.of());
    }

    void formError(HttpServletRequest request, String message, Map<String, String> entered) {
        set(request, "employeeError", message, entered);
    }

    private void set(HttpServletRequest request, String key, String message, Map<String, String> entered) {
        request.getSession().setAttribute(name() + ".feedback", new Message(key, message, entered));
    }

    void expose(HttpServletRequest request) {
        HttpSession session = request.getSession();
        String key = name() + ".feedback";
        if (session.getAttribute(key) instanceof Message message) {
            session.removeAttribute(key);
            request.setAttribute(message.key(), message.text());
            request.setAttribute("employeeEntered", message.entered());
        }
    }

    private record Message(String key, String text, Map<String, String> entered) implements java.io.Serializable {}
}
