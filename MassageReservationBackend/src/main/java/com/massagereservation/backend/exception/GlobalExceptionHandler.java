package com.massagereservation.backend.exception;

import com.massagereservation.backend.dto.common.ApiErrorDetail;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ProblemDetail> handleBusiness(
      @NonNull BusinessException ex, @NonNull HttpServletRequest request) {
    List<ApiErrorDetail> errors =
        List.of(ApiErrorDetail.builder().code(ex.getCode()).message(ex.getMessage()).build());
    ProblemDetail problemDetail =
        problemDetail(ex.getStatus().value(), ex.getMessage(), ex.getCode(), errors, request);
    return ResponseEntity.status(ex.getStatus().value()).body(problemDetail);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleValidation(
      @NonNull MethodArgumentNotValidException ex, @NonNull HttpServletRequest request) {
    List<ApiErrorDetail> errors =
        ex.getBindingResult().getFieldErrors().stream().map(this::mapFieldError).toList();
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.BAD_REQUEST.value(),
            "Datos de entrada inválidos",
            "VALIDATION_ERROR",
            errors,
            request);
    return ResponseEntity.badRequest().body(problemDetail);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ProblemDetail> handleConstraintViolation(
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
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.BAD_REQUEST.value(),
            "Datos de entrada inválidos",
            "CONSTRAINT_VIOLATION",
            errors,
            request);
    return ResponseEntity.badRequest().body(problemDetail);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ProblemDetail> handleTypeMismatch(
      @NonNull MethodArgumentTypeMismatchException ex, @NonNull HttpServletRequest request) {
    ApiErrorDetail error =
        ApiErrorDetail.builder()
            .code("TYPE_MISMATCH")
            .field(ex.getName())
            .message("Valor inválido para '" + ex.getName() + "'")
            .build();
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.BAD_REQUEST.value(),
            "Datos de entrada inválidos",
            "TYPE_MISMATCH",
            List.of(error),
            request);
    return ResponseEntity.badRequest().body(problemDetail);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ProblemDetail> handleMissingParam(
      @NonNull MissingServletRequestParameterException ex, @NonNull HttpServletRequest request) {
    ApiErrorDetail error =
        ApiErrorDetail.builder()
            .code("MISSING_PARAM")
            .field(ex.getParameterName())
            .message("El parámetro '" + ex.getParameterName() + "' es obligatorio")
            .build();
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.BAD_REQUEST.value(),
            "Datos de entrada inválidos",
            "MISSING_PARAM",
            List.of(error),
            request);
    return ResponseEntity.badRequest().body(problemDetail);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> handleUnreadable(
      @NonNull HttpMessageNotReadableException ex, @NonNull HttpServletRequest request) {
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.BAD_REQUEST.value(),
            "Cuerpo de la solicitud no válido",
            "MALFORMED_BODY",
            List.of(
                ApiErrorDetail.builder()
                    .code("MALFORMED_BODY")
                    .message("El JSON enviado no es válido")
                    .build()),
            request);
    return ResponseEntity.badRequest().body(problemDetail);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ProblemDetail> handleMethodNotSupported(
      @NonNull HttpRequestMethodNotSupportedException ex, @NonNull HttpServletRequest request) {
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.METHOD_NOT_ALLOWED.value(),
            "Método no permitido",
            "METHOD_NOT_ALLOWED",
            List.of(
                ApiErrorDetail.builder()
                    .code("METHOD_NOT_ALLOWED")
                    .message("Método HTTP no soportado: " + ex.getMethod())
                    .build()),
            request);
    return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(problemDetail);
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ProblemDetail> handleMediaTypeNotSupported(
      @NonNull HttpMediaTypeNotSupportedException ex, @NonNull HttpServletRequest request) {
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
            "Tipo de medio no soportado",
            "UNSUPPORTED_MEDIA_TYPE",
            List.of(
                ApiErrorDetail.builder()
                    .code("UNSUPPORTED_MEDIA_TYPE")
                    .message("El Content-Type enviado no es soportado")
                    .build()),
            request);
    return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(problemDetail);
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ProblemDetail> handleNotFound(
      @NonNull NoResourceFoundException ex, @NonNull HttpServletRequest request) {
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.NOT_FOUND.value(),
            "Recurso no encontrado",
            "NOT_FOUND",
            List.of(
                ApiErrorDetail.builder()
                    .code("NOT_FOUND")
                    .message("La ruta solicitada no existe")
                    .build()),
            request);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problemDetail);
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ProblemDetail> handleDataIntegrity(
      @NonNull DataIntegrityViolationException ex, @NonNull HttpServletRequest request) {
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.CONFLICT.value(),
            "Conflicto con los datos existentes",
            "DATA_CONFLICT",
            List.of(
                ApiErrorDetail.builder()
                    .code("DATA_CONFLICT")
                    .message("Ya existe un registro con los mismos valores únicos")
                    .build()),
            request);
    return ResponseEntity.status(HttpStatus.CONFLICT).body(problemDetail);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ProblemDetail> handleAccessDenied(
      @NonNull AccessDeniedException ex, @NonNull HttpServletRequest request) {
    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.FORBIDDEN.value(),
            "No tienes permisos para ejecutar esta operación",
            "ACCESS_DENIED",
            List.of(
                ApiErrorDetail.builder().code("ACCESS_DENIED").message(ex.getMessage()).build()),
            request);
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problemDetail);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> handleUnexpected(
      @NonNull Exception ex, @NonNull HttpServletRequest request) {
    log.error(
        "unhandled_exception path={} traceId={}", request.getRequestURI(), traceId(request), ex);

    ProblemDetail problemDetail =
        problemDetail(
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "Ocurrió un error interno",
            "INTERNAL_ERROR",
            List.of(
                ApiErrorDetail.builder()
                    .code("INTERNAL_ERROR")
                    .message("Ocurrió un error interno")
                    .build()),
            request);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problemDetail);
  }

  private ProblemDetail problemDetail(
      int status,
      String title,
      String code,
      List<ApiErrorDetail> errors,
      HttpServletRequest request) {
    ProblemDetail problemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), title);
    problemDetail.setTitle(title);
    problemDetail.setInstance(URI.create(request.getRequestURI()));
    problemDetail.setProperty("errors", errors);
    problemDetail.setProperty("traceId", traceId(request));
    problemDetail.setProperty("code", code);
    problemDetail.setProperty("message", title);
    return problemDetail;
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
