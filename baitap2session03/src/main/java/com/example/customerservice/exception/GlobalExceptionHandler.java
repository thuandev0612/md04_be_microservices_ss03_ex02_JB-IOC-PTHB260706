package com.example.customerservice.exception;

import java.time.LocalDateTime;
import java.time.ZoneId;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final ZoneId ERROR_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<ApiResponseError> notFound(CustomerNotFoundException cause) {
        return error(HttpStatus.NOT_FOUND, cause.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponseError> unauthorized(InvalidCredentialsException cause) {
        return error(HttpStatus.UNAUTHORIZED, cause.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponseError> badRequest() {
        return error(HttpStatus.BAD_REQUEST, "Dữ liệu yêu cầu không hợp lệ.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponseError> integrityError(DataIntegrityViolationException cause) {
        for (Throwable current = cause; current != null; current = current.getCause()) {
            if (current instanceof ConstraintViolationException violation
                    && "23505".equals(violation.getSQLState())) {
                String constraint = violation.getConstraintName();
                if ("uk_customers_email".equals(constraint)) {
                    return error(HttpStatus.CONFLICT, "Email đã được sử dụng.");
                }
            }
        }
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Không thể lưu dữ liệu khách hàng.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponseError> accessError(ResponseStatusException cause) {
        return error(HttpStatus.valueOf(cause.getStatusCode().value()), cause.getReason());
    }

    private ResponseEntity<ApiResponseError> error(HttpStatus status, String message) {
        ApiResponseError body = new ApiResponseError(LocalDateTime.now(ERROR_ZONE), status.value(),
                status.getReasonPhrase(), message);
        return ResponseEntity.status(status).body(body);
    }
}
