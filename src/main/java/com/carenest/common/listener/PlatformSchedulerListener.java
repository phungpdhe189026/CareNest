package com.carenest.common.listener;

import com.carenest.booking.dao.BookingDAO;
import com.carenest.common.DbContext;
import com.carenest.health.dao.TelemetryLiveCache;
import com.carenest.health.service.TelemetrySosService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Schedules periodic platform dispatching for due {@code SCHEDULED} bookings,
 * {@code SEARCHING_CAREGIVER} retries, expired search cleanups, and 3-tier SOS escalations.
 */
@WebListener
public class PlatformSchedulerListener implements ServletContextListener {

    private ScheduledExecutorService scheduler;
    private final BookingDAO bookingDAO = new BookingDAO();
    private final TelemetrySosService telemetrySosService = new TelemetrySosService();

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "carenest-platform-dispatcher");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(this::runTickSafely, 10, 15, TimeUnit.SECONDS);
    }

    private void runTickSafely() {
        try {
            bookingDAO.processPlatformDispatchTick();
        } catch (Exception e) {
            System.err.println("[PlatformSchedulerListener] Booking dispatch tick error: " + e.getMessage());
        }
        try {
            telemetrySosService.runEscalationTick();
        } catch (Exception e) {
            System.err.println("[PlatformSchedulerListener] SOS escalation tick error: " + e.getMessage());
        }
        try {
            telemetrySosService.cleanupExpiredTelemetryIfDue();
        } catch (Exception e) {
            System.err.println("[PlatformSchedulerListener] Telemetry retention cleanup error: " + e.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        TelemetryLiveCache.clearAll();
        DbContext.closePool();
    }
}
