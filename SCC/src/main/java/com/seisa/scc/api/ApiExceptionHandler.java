package com.seisa.scc.api;

import com.seisa.scc.domain.MonthClosedException;
import com.seisa.scc.persistence.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.sql.SQLException;

/**
 * Turns errors into HTTP responses.
 *
 * <p>The core throws ordinary Java exceptions and knows nothing about HTTP. This
 * class is the only place that chooses a status code. Every error has the same JSON
 * shape, with the explanation in {@code detail}. The parent class does the same for
 * Spring's own errors, such as JSON that cannot be read.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Answers 400 Bad Request. The core throws this exception for a missing value,
     * an unknown salesperson, and an unknown plan or bonus code.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    /** Answers 409 Conflict: the request is valid, but the month is already closed. */
    @ExceptionHandler(MonthClosedException.class)
    ProblemDetail monthClosed(MonthClosedException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    /**
     * Answers 503 Service Unavailable. Only the SQL state is logged, because the
     * full database error can contain the connection URL and password.
     */
    @ExceptionHandler(DataAccessException.class)
    ProblemDetail databaseUnavailable(DataAccessException error) {
        String sqlState =
                error.getCause() instanceof SQLException sql ? sql.getSQLState() : "unknown";
        LOG.error("{} (SQL state {})", error.getMessage(), sqlState);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, error.getMessage());
    }
}
