package com.carenest.common;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Provides pooled JDBC connections via HikariCP configured from {@code src/main/resources/db.properties}.
 */
public class DbContext {

    private static final String PROPERTIES_FILE = "db.properties";
    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;
    private static final HikariDataSource DATA_SOURCE;

    static {
        Properties props = new Properties();
        try (InputStream is = DbContext.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (is == null) {
                throw new IllegalStateException(
                        "Cannot find " + PROPERTIES_FILE + " on classpath. Copy db.properties to db.properties.");
            }
            props.load(is);

            String driver = props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver").trim();
            URL = requireProperty(props, "db.url");
            USER = requireProperty(props, "db.user");
            PASSWORD = props.getProperty("db.password", "");

            Class.forName(driver);
            HikariConfig config = new HikariConfig();
            config.setPoolName("CareNestHikariPool");
            config.setJdbcUrl(URL);
            config.setUsername(USER);
            config.setPassword(PASSWORD);
            config.setDriverClassName(driver);
            config.setMaximumPoolSize(20);
            config.setMinimumIdle(2);
            config.setConnectionTimeout(5000L);
            config.setIdleTimeout(120000L);
            config.setMaxLifetime(1800000L);
            config.setThreadFactory(r -> {
                Thread t = new Thread(r, "carenest-hikari-worker");
                t.setDaemon(true);
                return t;
            });
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            DATA_SOURCE = new HikariDataSource(config);
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Failed to load " + PROPERTIES_FILE + ": " + e.getMessage());
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("JDBC driver class not found: " + e.getMessage());
        }
    }

    private DbContext() {
    }

    /**
     * Borrows a JDBC connection from the HikariCP pool (with DriverManager fallback after shutdown).
     *
     * @return an active {@link Connection}
     * @throws SQLException if a database access error occurs
     */
    public static Connection getConnection() throws SQLException {
        if (DATA_SOURCE != null && !DATA_SOURCE.isClosed()) {
            return DATA_SOURCE.getConnection();
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Closes the HikariCP connection pool cleanly during application undeploy or shutdown.
     */
    public static void closePool() {
        if (DATA_SOURCE != null && !DATA_SOURCE.isClosed()) {
            DATA_SOURCE.close();
        }
    }

    private static String requireProperty(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required database property: " + key);
        }
        return value.trim();
    }
}
