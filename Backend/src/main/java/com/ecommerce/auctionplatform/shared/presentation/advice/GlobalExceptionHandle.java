package com.ecommerce.auctionplatform.shared.presentation.advice;

import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import com.ecommerce.auctionplatform.shared.application.exception.FileStorageException;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;
import com.ecommerce.auctionplatform.shared.presentation.utils.Translator;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.NoSuchMessageException;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.MethodArgumentNotValidException;

import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandle {

    private static final String URL_PROBLEM = "https://api.auctionplatform.com/problems";
    private static final String CORRELATION_ID_KEY = "correlationId";

    @ExceptionHandler({MissingServletRequestPartException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ProblemDetail> handleMissingRequestPart(Exception exception) {
        String detail = getMessageOrDefault("error.validation", "Required request parameter or file is missing");
        ProblemDetail problem = buildProblemDetail(HttpStatus.BAD_REQUEST, "Bad Request", "/bad-request", "BAD_REQUEST", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidationException(MethodArgumentNotValidException exception) {
        String errorMessage = exception.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));
        String title = getMessageOrDefault("error.validation", "Validation Failed");
        ProblemDetail problem = buildProblemDetail(HttpStatus.UNPROCESSABLE_ENTITY, title, "/validation-error", "VALIDATION_ERROR", errorMessage);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(problem);
    }

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ProblemDetail> handleFileStorageException(FileStorageException exception) {
        String detail = getMessageOrDefault("error.internal", "File storage operation failed");
        ProblemDetail problem = buildProblemDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", "/file-storage-error", "FILE_STORAGE_ERROR", detail);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ProblemDetail> handleAppException(AppException exception) {
        ErrorCode errorCode = exception.getErrorCode();
        HttpStatus status = ErrorHttpStatusMapper.toHttpStatus(errorCode);
        String detail = getMessageOrDefault("error." + errorCode.name(), errorCode.getMessage());
        String path = "/" + errorCode.name().toLowerCase().replace("_", "-");
        ProblemDetail problem = buildProblemDetail(status, status.getReasonPhrase(), path, errorCode.name(), detail);
        if (errorCode.getStatus() >= 1000) {
            problem.setProperty("business_code", errorCode.getStatus());
        }
        return ResponseEntity.status(status).body(problem);
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomainException(DomainException exception) {
        com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode domainErrorCode = exception.getErrorCode();
        int httpStatusCode = domainErrorCode != null ? domainErrorCode.getHttpStatus() : 400;
        HttpStatus status = HttpStatus.resolve(httpStatusCode);
        if (status == null) {
            status = HttpStatus.BAD_REQUEST;
        }

        String code = domainErrorCode != null ? domainErrorCode.name() : "BUSINESS_ERROR";
        String defaultDetail = domainErrorCode != null ? domainErrorCode.getMessage() : exception.getMessage();
        String detail = getMessageOrDefault("error." + code, defaultDetail != null ? defaultDetail : code);
        String path = "/" + code.toLowerCase().replace("_", "-");
        ProblemDetail problem = buildProblemDetail(status, status.getReasonPhrase(), path, code, detail);

        Integer businessCode = domainErrorCode != null ? domainErrorCode.getBusinessCode() : null;
        if (businessCode != null) {
            problem.setProperty("business_code", businessCode);
        }
        return ResponseEntity.status(status).body(problem);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDeniedException(AccessDeniedException exception) {
        String detail = getMessageOrDefault("error.forbidden", "Bạn không có quyền thực hiện hành động này hoặc truy cập tài nguyên được yêu cầu");
        ProblemDetail problem = buildProblemDetail(HttpStatus.FORBIDDEN, "Forbidden", "/forbidden", "FORBIDDEN", detail);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problem);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthenticationException(AuthenticationException exception) {
        String detail = getMessageOrDefault("error.unauthorized", "Yêu cầu xác thực tài khoản để truy cập tài nguyên này (Token không hợp lệ hoặc đã hết hạn)");
        ProblemDetail problem = buildProblemDetail(HttpStatus.UNAUTHORIZED, "Unauthorized", "/unauthorized", "UNAUTHORIZED", detail);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleHttpMessageNotReadable(HttpMessageNotReadableException exception) {
        String detail = getMessageOrDefault("error.malformed_json", "Dữ liệu yêu cầu không hợp lệ hoặc sai định dạng JSON");
        ProblemDetail problem = buildProblemDetail(HttpStatus.BAD_REQUEST, "Bad Request", "/malformed-json", "MALFORMED_JSON", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException exception) {
        String paramName = exception.getName();
        String detail = String.format("Tham số '%s' có giá trị không đúng kiểu dữ liệu yêu cầu", paramName);
        ProblemDetail problem = buildProblemDetail(HttpStatus.BAD_REQUEST, "Bad Request", "/invalid-parameter", "INVALID_PARAMETER_TYPE", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception) {
        String detail = String.format("Phương thức HTTP '%s' không được hỗ trợ cho endpoint này", exception.getMethod());
        ProblemDetail problem = buildProblemDetail(HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed", "/method-not-allowed", "METHOD_NOT_ALLOWED", detail);
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(problem);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> handleNoResourceFound(NoResourceFoundException exception) {
        String detail = String.format("Không tìm thấy tài nguyên hoặc endpoint '%s'", exception.getResourcePath());
        ProblemDetail problem = buildProblemDetail(HttpStatus.NOT_FOUND, "Not Found", "/not-found", "ENDPOINT_NOT_FOUND", detail);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, CannotAcquireLockException.class})
    public ResponseEntity<ProblemDetail> handleConcurrencyConflict(Exception exception) {
        log.warn("Concurrency conflict: {}", exception.getMessage());
        String detail = getMessageOrDefault("error.concurrency_conflict",
                "Dữ liệu vừa được cập nhật bởi thao tác khác, vui lòng thử lại");
        ProblemDetail problem = buildProblemDetail(HttpStatus.CONFLICT, "Conflict", "/concurrency-conflict", "CONCURRENCY_CONFLICT", detail);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        log.warn("Data integrity violation: {}", exception.getMessage());
        String detail = getMessageOrDefault("error.data_conflict",
                "Dữ liệu bị trùng lặp hoặc vi phạm ràng buộc toàn vẹn");
        ProblemDetail problem = buildProblemDetail(HttpStatus.CONFLICT, "Conflict", "/data-conflict", "DATA_CONFLICT", detail);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleGenericException(Exception exception) {
        log.error("Unhandled exception: {}", exception.getMessage(), exception);
        String detail = getMessageOrDefault("error.internal", "Internal server error");
        ProblemDetail problem = buildProblemDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error", "/internal-server-error", "INTERNAL_SERVER_ERROR", detail);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }

    /**
     * Tạo ProblemDetail chuẩn RFC 9457 tích hợp sẵn correlation_id (trackId) từ MDC
     */
    private ProblemDetail buildProblemDetail(HttpStatus status, String title, String pathSuffix, String code, String detail) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
        problemDetail.setTitle(title);
        problemDetail.setType(URI.create(URL_PROBLEM + pathSuffix));
        problemDetail.setProperty("code", code);

        String correlationId = MDC.get(CORRELATION_ID_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            problemDetail.setProperty("correlation_id", correlationId);
        }

        return problemDetail;
    }

    private String getMessageOrDefault(String code, String defaultMessage) {
        try {
            String translated = Translator.toMessage(code);
            if (translated != null && !translated.equals(code)) {
                return translated;
            }
            return defaultMessage;
        } catch (NoSuchMessageException e) {
            return defaultMessage;
        } catch (Exception e) {
            return defaultMessage;
        }
    }
}
