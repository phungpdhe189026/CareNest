package com.carenest.health.controller;

import com.carenest.common.util.JsonUtil;
import com.carenest.health.dto.TelemetryIngestResultDTO;
import com.carenest.health.service.TelemetrySosService;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Public hardware ingest API for ESP32 Smartwatches ({@code POST /api/iot-telemetry}).
 * Reads vital signs (heartRate, spo2) and physical red SOS button state, stores telemetry,
 * and triggers Tier-1/Tier-2 SOS alerts against {@code SystemRules}.
 */
@WebServlet(name = "IotTelemetryServlet", urlPatterns = {"/api/iot-telemetry"})
public class IotTelemetryServlet extends HttpServlet {

    private final TelemetrySosService service = new TelemetrySosService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        JsonObject status = new JsonObject();
        status.addProperty("status", "ready");
        status.addProperty("endpoint", "/api/iot-telemetry");
        status.addProperty("method", "POST");
        response.getWriter().write(JsonUtil.toJson(status));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json; charset=UTF-8");
        String rawBody = readRequestBody(request);
        if (rawBody.isBlank()) {
            writeJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "Empty JSON request body.");
            return;
        }

        JsonObject json;
        try {
            JsonElement parsed = JsonParser.parseString(rawBody);
            if (!parsed.isJsonObject()) {
                writeJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "JSON object expected.");
                return;
            }
            json = parsed.getAsJsonObject();
        } catch (JsonSyntaxException ex) {
            writeJsonError(response, HttpServletResponse.SC_BAD_REQUEST, "Malformed JSON payload.");
            return;
        }

        String deviceCode = firstString(json, "deviceCode", "device_code");
        Integer heartRate = firstInt(json, "heartRate", "heart_rate", "bpm");
        Integer spo2 = firstInt(json, "spo2", "SpO2", "oxygen");
        boolean sos = firstBoolean(json, "sos", "sosPressed", "manualSos");
        Double lat = firstDouble(json, "lat", "latitude");
        Double lng = firstDouble(json, "lng", "longitude");

        try {
            TelemetryIngestResultDTO result = service.ingestTelemetry(deviceCode, heartRate, spo2, sos, lat, lng);
            response.setStatus(result.getHttpStatus());
            response.getWriter().write(JsonUtil.toJson(result));
        } catch (SQLException ex) {
            writeJsonError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Database error saving smartwatch telemetry.");
        }
    }

    private String readRequestBody(HttpServletRequest request) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
                if (sb.length() > 8192) {
                    break;
                }
            }
        }
        return sb.toString();
    }

    private void writeJsonError(HttpServletResponse response, int statusCode, String message) throws IOException {
        response.setStatus(statusCode);
        JsonObject err = new JsonObject();
        err.addProperty("ok", false);
        err.addProperty("httpStatus", statusCode);
        err.addProperty("message", message);
        response.getWriter().write(JsonUtil.toJson(err));
    }

    private String firstString(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                try {
                    return obj.get(key).getAsString();
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private Integer firstInt(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                try {
                    return (int) Math.round(obj.get(key).getAsDouble());
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private Double firstDouble(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                try {
                    return obj.get(key).getAsDouble();
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private boolean firstBoolean(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.get(key).isJsonNull()) {
                try {
                    JsonElement el = obj.get(key);
                    if (el.getAsJsonPrimitive().isBoolean()) {
                        return el.getAsBoolean();
                    }
                    if (el.getAsJsonPrimitive().isNumber()) {
                        return el.getAsInt() != 0;
                    }
                    return Boolean.parseBoolean(el.getAsString());
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }
}
