package com.massagereservation.backend.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TraceIdUtilsTest {

  @Mock private HttpServletRequest request;

  @Test
  void getOrCreate_generatesAndStoresWhenMissing() {
    when(request.getAttribute("traceId")).thenReturn(null);

    String traceId = TraceIdUtils.getOrCreate(request);

    assertThat(traceId).isNotBlank();
    verify(request).setAttribute("traceId", traceId);
  }

  @Test
  void getOrCreate_returnsExistingWhenPresent() {
    when(request.getAttribute("traceId")).thenReturn("existing-trace");

    String traceId = TraceIdUtils.getOrCreate(request);

    assertThat(traceId).isEqualTo("existing-trace");
  }
}
