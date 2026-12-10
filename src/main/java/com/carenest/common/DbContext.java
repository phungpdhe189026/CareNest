package com.carenest.common;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Provides JDBC connections configured via {@code src/main/resources/db.properties}.
 */
public class DbContext {

    private static final String PROPERTIES_FILE = "db.properties";
    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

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
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Failed to load " + PROPERTIES_FILE + ": " + e.getMessage());
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("JDBC driver class not found: " + e.getMessage());
        }
    }

    private DbContext() {
    }

    /**
     * Opens a new JDBC connection using the configured database properties.
     *
     * @return an active {@link Connection}
     * @throws SQLException if a database access error occurs
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String requireProperty(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required database property: " + key);
        }
        return value.trim();
    }
}
