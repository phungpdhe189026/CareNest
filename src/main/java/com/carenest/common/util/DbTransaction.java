package com.carenest.common.util;

import com.carenest.common.DbContext;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Coordinates atomic JDBC transactions across one or more DAOs while isolating
 * rollback and {@code autoCommit} restoration from business services.
 */
public final class DbTransaction {

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlVoidWork {
        void execute(Connection conn) throws SQLException;
    }

    private static final DbTransaction DEFAULT = new DbTransaction(DbContext::getConnection);

    private final ConnectionSupplier connectionSupplier;

    public DbTransaction() {
        this(DbContext::getConnection);
    }

    public DbTransaction(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = connectionSupplier;
    }

    /**
     * Opens a standalone read/non-transactional JDBC connection from the configured pool/supplier.
     */
    public Connection openConnection() throws SQLException {
        return connectionSupplier.get();
    }

    /**
     * Executes {@code work} inside a single JDBC transaction, committing on success
     * and rolling back on any {@link SQLException} or unchecked exception.
     */
    public <T> T run(SqlWork<T> work) throws SQLException {
        try (Connection conn = connectionSupplier.get()) {
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                rollbackQuietly(conn, ex);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(conn);
            }
        }
    }

    /**
     * Executes {@code work} inside a single JDBC transaction with no return value.
     */
    public void runVoid(SqlVoidWork work) throws SQLException {
        run(conn -> {
            work.execute(conn);
            return null;
        });
    }

    /**
     * Static convenience delegating to the default {@link DbContext} pool.
     */
    public static <T> T execute(SqlWork<T> work) throws SQLException {
        return DEFAULT.run(work);
    }

    /**
     * Static convenience delegating to the default {@link DbContext} pool.
     */
    public static void executeVoid(SqlVoidWork work) throws SQLException {
        DEFAULT.runVoid(work);
    }

    private static void rollbackQuietly(Connection conn, Exception primary) {
        try {
            conn.rollback();
        } catch (SQLException suppressed) {
            primary.addSuppressed(suppressed);
        }
    }

    private static void restoreAutoCommitQuietly(Connection conn) {
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Connection is about to be closed/returned to pool.
        }
    }
}
