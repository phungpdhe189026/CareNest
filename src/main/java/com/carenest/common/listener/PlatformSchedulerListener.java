package com.carenest.common.listener;

import com.carenest.booking.dao.BookingDAO;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Schedules periodic platform dispatching for due {@code SCHEDULED} bookings,
 * {@code SEARCHING_CAREGIVER} retries, and expired search cleanups.
 */
@WebListener
public class PlatformSchedulerListener implements ServletContextListener {

    private ScheduledExecutorService scheduler;
    private final BookingDAO bookingDAO = new BookingDAO();

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "carenest-platform-dispatcher");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(this::runTickSafely, 15, 30, TimeUnit.SECONDS);
    }

    private void runTickSafely() {
        try {
            bookingDAO.processPlatformDispatchTick();
        } catch (Exception e) {
            System.err.println("[PlatformSchedulerListener] Dispatch tick error: " + e.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
