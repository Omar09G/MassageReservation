package com.massagereservation.backend.exception;

import com.massagereservation.backend.dto.common.ApiErrorDetail;
import com.massagereservation.backend.dto.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ApiResponse<Void>> handleBusiness(
      @NonNull BusinessException ex, @NonNull HttpServletRequest request) {
    return ResponseEntity.status(ex.getStatus().value())
        .body(
            ApiResponse.failure(
                ex.getMessage(),
                List.of(
                    ApiErrorDetail.builder().code(ex.getCode()).message(ex.getMessage()).build()),
                traceId(request)));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiResponse<Void>> handleValidation(
      @NonNull MethodArgumentNotValidException ex, @NonNull HttpServletRequest request) {
    List<ApiErrorDetail> errors =
        ex.getBindingResult().getFieldErrors().stream().map(this::mapFieldError).toList();
    return ResponseEntity.badRequest()
        .body(ApiResponse.failure("Datos de entrada inválidos", errors, traceId(request)));
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
      @NonNull ConstraintViolationException ex, @NonNull HttpServletRequest request) {
    List<ApiErrorDetail> errors =
        ex.getConstraintViolations().stream()
            .map(
                violation ->
                    ApiErrorDetail.builder()
                        .code("CONSTRAINT_VIOLATION")
                        .field(violation.getPropertyPath().toString())
                        .message(violation.getMessage())
                        .build())
            .toList();
    return ResponseEntity.badRequest()
        .body(ApiResponse.failure("Datos de entrada inválidos", errors, traceId(request)));
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ApiResponse<Void>> handleAccessDenied(
      @NonNull AccessDeniedException ex, @NonNull HttpServletRequest request) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .body(
            ApiResponse.failure(
                "No tienes permisos para ejecutar esta operación",
                List.of(
                    ApiErrorDetail.builder()
                        .code("ACCESS_DENIED")
                        .message(ex.getMessage())
                        .build()),
                traceId(request)));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiResponse<Void>> handleUnexpected(
      @NonNull Exception ex, @NonNull HttpServletRequest request) {

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(
            ApiResponse.failure(
                "Ocurrió un error interno",
                List.of(
                    ApiErrorDetail.builder()
                        .code("INTERNAL_ERROR")
                        .message("Ocurrió un error interno")
                        .build()),
                traceId(request)));
  }

  private ApiErrorDetail mapFieldError(FieldError fieldError) {
    return ApiErrorDetail.builder()
        .code("VALIDATION_ERROR")
        .field(fieldError.getField())
        .message(fieldError.getDefaultMessage())
        .build();
  }

  private String traceId(HttpServletRequest request) {
    Object traceId = request.getAttribute("traceId");
    return traceId != null ? traceId.toString() : UUID.randomUUID().toString();
  }
}
