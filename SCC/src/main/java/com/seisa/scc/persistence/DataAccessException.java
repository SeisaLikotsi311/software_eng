package com.seisa.scc.persistence;

/**
 * Reports that storage could not be read or written.
 *
 * <p>JDBC repositories wrap {@link java.sql.SQLException} in this unchecked type,
 * so the repository interfaces do not reveal that JDBC is behind them. The
 * original error is kept as the cause.
 */
public final class DataAccessException extends RuntimeException {
    /**
     * @param message what the repository was trying to do
     * @param cause the original storage error
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
