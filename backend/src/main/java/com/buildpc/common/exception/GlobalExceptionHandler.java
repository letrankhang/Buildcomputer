package com.buildpc.common.exception;

import java.util.List;

import com.buildpc.common.web.RequestIdFilter;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private record Problem(String code, String title, String detail) {
    }

    private static final Problem VALIDATION =
            new Problem("VALIDATION_FAILED", "Dữ liệu chưa hợp lệ", "Vui lòng kiểm tra lại các trường được báo lỗi");
    private static final Problem CONCURRENT_UPDATE =
            new Problem("CONCURRENT_UPDATE", "Dữ liệu vừa được thay đổi", "Vui lòng tải lại trang rồi thử lại");
    private static final Problem UNAUTHENTICATED =
            new Problem("UNAUTHENTICATED", "Bạn chưa đăng nhập", "Vui lòng đăng nhập để tiếp tục");
    private static final Problem FORBIDDEN =
            new Problem("FORBIDDEN", "Không có quyền", "Tài khoản của bạn không có quyền thực hiện việc này");
    private static final Problem INTERNAL =
            new Problem("INTERNAL_ERROR", "Lỗi hệ thống", "Có lỗi xảy ra, vui lòng thử lại sau");

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Object> handleApi(ApiException ex) {
        return respond(ex, ex.status(), new Problem(ex.code(), ex.title(), ex.getMessage()), List.of(), ex.headers());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<Object> handleOptimisticLock(OptimisticLockingFailureException ex) {
        return respond(ex, HttpStatus.CONFLICT, CONCURRENT_UPDATE, List.of(), HttpHeaders.EMPTY);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Object> handleUnauthenticated(AuthenticationException ex) {
        var headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return respond(ex, HttpStatus.UNAUTHORIZED, UNAUTHENTICATED, List.of(), headers);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Object> handleForbidden(AccessDeniedException ex) {
        return respond(ex, HttpStatus.FORBIDDEN, FORBIDDEN, List.of(), HttpHeaders.EMPTY);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex) {
        return respond(ex, HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL, List.of(), HttpHeaders.EMPTY);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var errors = ex.getBindingResult().getAllErrors().stream()
                .map(GlobalExceptionHandler::toItem)
                .toList();
        var wrongType = ex.getBindingResult().getFieldErrors().stream().anyMatch(FieldError::isBindingFailure);
        return respond(ex, status, wrongType ? describe(status) : VALIDATION, errors, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) { // An invalid return value is our bug, not the caller's.
            return respond(ex, status, INTERNAL, List.of(), headers);
        }
        var errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(e -> new FieldErrorItem(fieldName(e, result.getMethodParameter().getParameterName()),
                                e.getDefaultMessage())))
                .toList();
        return respond(ex, status, VALIDATION, errors, headers);
    }

    /** Every other Spring MVC error ends here. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return respond(ex, status, describe(status), List.of(), headers);
    }

    private static FieldErrorItem toItem(ObjectError error) {
        if (!(error instanceof FieldError field)) {
            return new FieldErrorItem(error.getObjectName(), error.getDefaultMessage());
        }
        // The default message of a failed conversion names Java classes.
        return new FieldErrorItem(field.getField(),
                field.isBindingFailure() ? "Sai kiểu dữ liệu" : field.getDefaultMessage());
    }

    private static String fieldName(MessageSourceResolvable error, String parameterName) {
        return error instanceof FieldError f ? f.getField() : parameterName;
    }

    private static Problem describe(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return INTERNAL;
        }
        return switch (status.value()) {
            case 404 -> new Problem("NOT_FOUND", "Không tìm thấy", "Đường dẫn không tồn tại");
            case 405 -> new Problem("METHOD_NOT_ALLOWED", "Phương thức không được hỗ trợ",
                    "Đường dẫn này không hỗ trợ phương thức vừa gọi");
            case 406 -> new Problem("NOT_ACCEPTABLE", "Định dạng không được hỗ trợ",
                    "Không trả được kiểu dữ liệu trong header Accept");
            case 413 -> new Problem("PAYLOAD_TOO_LARGE", "Dữ liệu quá lớn", "Dữ liệu gửi lên vượt quá giới hạn");
            case 415 -> new Problem("UNSUPPORTED_MEDIA_TYPE", "Định dạng không được hỗ trợ",
                    "Không đọc được kiểu dữ liệu trong header Content-Type");
            default -> new Problem("MALFORMED_REQUEST", "Yêu cầu không hợp lệ",
                    "Dữ liệu gửi lên sai định dạng hoặc thiếu tham số");
        };
    }

    private static ResponseEntity<Object> respond(Exception ex, HttpStatusCode status, Problem problem,
            List<FieldErrorItem> errors, HttpHeaders headers) {
        if (status.is5xxServerError()) {
            log.error("Request failed with {}", problem.code(), ex);
        } else {
            log.warn("Request rejected with {} {}: {}", status.value(), problem.code(), ex.getClass().getSimpleName());
        }
        var body = new ProblemResponse(problem.title(), status.value(), problem.code(), problem.detail(), errors,
                MDC.get(RequestIdFilter.MDC_KEY));
        return ResponseEntity.status(status).headers(headers).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body);
    }
}
