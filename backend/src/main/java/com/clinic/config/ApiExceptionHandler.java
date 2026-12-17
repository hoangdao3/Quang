package com.clinic.config;

import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Keeps errors from direct module calls consistent across every controller. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {
    private ResponseEntity<?> error(HttpStatusCode status, int code, String message) {
        return ResponseEntity.status(status).body(Map.of("code", code, "message", message));
    }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<?> denied(AccessDeniedException e) { return error(HttpStatusCode.valueOf(403), 403, "Không có quyền truy cập."); }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    ResponseEntity<?> invalid(RuntimeException e) { return error(HttpStatusCode.valueOf(400), 400, e.getMessage() == null ? "Yêu cầu không hợp lệ." : e.getMessage()); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalidFields(MethodArgumentNotValidException e) {
        return error(HttpStatusCode.valueOf(400), 400, "Vui lòng kiểm tra các trường thông tin đã nhập.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException e) { return error(e.getStatusCode(), e.getStatusCode().value(), e.getReason() == null ? "Yêu cầu không hợp lệ." : e.getReason()); }

    @ExceptionHandler(com.product_inventory_service.product_inventory_service.exception.AppException.class)
    ResponseEntity<?> inventory(com.product_inventory_service.product_inventory_service.exception.AppException e) {
        var code = e.getErrorCode(); return error(code.getStatusCode(), code.getCode(), code.getMessage());
    }
    @ExceptionHandler(com.service.medical_record_service.exception.AppException.class)
    ResponseEntity<?> record(com.service.medical_record_service.exception.AppException e) {
        var code = e.getErrorCode(); return error(code.getStatusCode(), code.getCode(), code.getMessage());
    }
    @ExceptionHandler(com.service.appointment_service.exception.AppException.class)
    ResponseEntity<?> appointment(com.service.appointment_service.exception.AppException e) {
        var code = e.getErrorCode(); return error(code.getStatusCode(), code.getCode(), code.getMessage());
    }
    @ExceptionHandler(com.service.sys_srv.exception.AppException.class)
    ResponseEntity<?> user(com.service.sys_srv.exception.AppException e) {
        var code = e.getErrorCode(); return error(code.getStatusCode(), code.getCode(), code.getMessage());
    }
}
