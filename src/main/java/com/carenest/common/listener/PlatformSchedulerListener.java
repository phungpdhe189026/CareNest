package com.carenest.common.listener;

import com.carenest.device.dao.DeviceOrderDAO;
import com.carenest.payment.dao.PaymentDAO;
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
    private final DeviceOrderDAO devices = new DeviceOrderDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final TelemetrySosService telemetrySosService = new TelemetrySosService();

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "carenest-platform-dispatcher");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(this::runTickSafely, 5, 5, TimeUnit.SECONDS);
    }

    private void runTickSafely() {
        try {
            PaymentDAO.expirePending();
        } catch (Exception e) {
            System.err.println("[PlatformSchedulerListener] Payment expiry error: " + e.getMessage());
        }
        try {
            bookingDAO.processPlatformDispatchTick();
        } catch (Exception e) {
            System.err.println("[PlatformSchedulerListener] Booking dispatch tick error: " + e.getMessage());
        }
        try {
            devices.expireUnpaid();
        } catch (Exception e) {
            System.err.println("[PlatformSchedulerListener] Device expiry error: " + e.getMessage());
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
