package com.massagereservation.backend.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.dto.common.ApiErrorDetail;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@SuppressWarnings("unchecked")
class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  private HttpServletRequest request(String uri) {
    HttpServletRequest request = mock(HttpServletRequest.class);
    when(request.getRequestURI()).thenReturn(uri);
    when(request.getAttribute("traceId")).thenReturn("trace-1");
    return request;
  }

  private void assertProblem(ProblemDetail problemDetail, int status, String code) {
    assertThat(problemDetail.getStatus()).isEqualTo(status);
    assertThat(problemDetail.getProperties()).containsEntry("code", code);
    assertThat(problemDetail.getProperties()).containsEntry("traceId", "trace-1");
  }

  @Test
  void handleBusiness_returnsProblemDetail() {
    BusinessException ex =
        new BusinessException("EMAIL_TAKEN", "Email en uso", HttpStatus.CONFLICT);
    var response = handler.handleBusiness(ex, request("/api/v1/users"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    ProblemDetail body = response.getBody();
    assertThat(body).isNotNull();
    assertProblem(body, 409, "EMAIL_TAKEN");
    assertThat(body.getProperties().get("errors")).isInstanceOf(java.util.List.class);
  }

  @Test
  void handleValidation_returnsFieldErrors() throws Exception {
    FieldError fieldError = new FieldError("user", "email", "must not be blank");
    BindingResult bindingResult = mock(BindingResult.class);
    when(bindingResult.getFieldErrors()).thenReturn(java.util.List.of(fieldError));
    MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

    var response = handler.handleValidation(ex, request("/api/v1/users"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    ProblemDetail body = response.getBody();
    assertThat(body).isNotNull();
    assertProblem(body, 400, "VALIDATION_ERROR");
    assertThat(body.getProperties().get("errors")).isInstanceOf(java.util.List.class);
  }

  @Test
  void handleTypeMismatch_returnsFieldName() {
    MethodArgumentTypeMismatchException ex =
        new MethodArgumentTypeMismatchException("abc", Integer.class, "age", null, null);

    var response = handler.handleTypeMismatch(ex, request("/api/v1/users"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    ProblemDetail body = response.getBody();
    assertThat(body).isNotNull();
    assertProblem(body, 400, "TYPE_MISMATCH");
    java.util.List<ApiErrorDetail> errors =
        (java.util.List<ApiErrorDetail>) body.getProperties().get("errors");
    assertThat(errors).extracting(ApiErrorDetail::field).containsExactly("age");
  }

  @Test
  void handleUnreadable_returnsMalformedBody() {
    HttpMessageNotReadableException ex =
        new HttpMessageNotReadableException("El JSON no es válido");

    var response = handler.handleUnreadable(ex, request("/api/v1/reservations"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertProblem(response.getBody(), 400, "MALFORMED_BODY");
  }

  @Test
  void handleMethodNotSupported_returnsMethodNotAllowed() {
    HttpRequestMethodNotSupportedException ex =
        new HttpRequestMethodNotSupportedException("DELETE");

    var response = handler.handleMethodNotSupported(ex, request("/api/v1/users"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    assertProblem(response.getBody(), 405, "METHOD_NOT_ALLOWED");
  }

  @Test
  void handleNotFound_returns404() {
    NoResourceFoundException ex =
        new NoResourceFoundException(org.springframework.http.HttpMethod.GET, "missing");

    var response = handler.handleNotFound(ex, request("/missing"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertProblem(response.getBody(), 404, "NOT_FOUND");
  }

  @Test
  void handleAccessDenied_returns403() {
    AccessDeniedException ex = new AccessDeniedException("Denied");

    var response = handler.handleAccessDenied(ex, request("/api/v1/admin"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    assertProblem(response.getBody(), 403, "ACCESS_DENIED");
  }

  @Test
  void handleUnexpected_returns500() {
    Exception ex = new RuntimeException("boom");

    var response = handler.handleUnexpected(ex, request("/api/v1/users"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertProblem(response.getBody(), 500, "INTERNAL_ERROR");
  }
}
