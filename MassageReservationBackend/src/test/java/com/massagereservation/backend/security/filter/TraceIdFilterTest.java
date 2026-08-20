package com.massagereservation.backend.security.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.tracing.Tracer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;

class TraceIdFilterTest {

  private final ObjectProvider<Tracer> tracerProvider = noopTracerProvider();
  private final TraceIdFilter filter = new TraceIdFilter(tracerProvider);

  @SuppressWarnings("unchecked")
  private static ObjectProvider<Tracer> noopTracerProvider() {
    ObjectProvider<Tracer> provider = mock(ObjectProvider.class);
    when(provider.getIfAvailable()).thenReturn(null);
    return provider;
  }

  @Test
  void setsHeaderAndMdcThenRemoves() throws Exception {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    FilterChain chain = mock(FilterChain.class);
    when(request.getAttribute("traceId")).thenReturn("trace-abc");

    filter.doFilter(request, response, chain);

    verify(response).setHeader("X-Trace-Id", "trace-abc");
    verify(chain).doFilter(request, response);
    assertThat(MDC.get("traceId")).isNull();
  }

  @Test
  void generatesTraceIdWhenAbsent() throws Exception {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    FilterChain chain = mock(FilterChain.class);
    when(request.getAttribute("traceId")).thenReturn(null);

    filter.doFilter(request, response, chain);

    ArgumentCaptor<String> nameCaptor = ArgumentCaptor.forClass(String.class);
    ArgumentCaptor<Object> valueCaptor = ArgumentCaptor.forClass(Object.class);
    verify(request, org.mockito.Mockito.atLeastOnce())
        .setAttribute(nameCaptor.capture(), valueCaptor.capture());
    assertThat(nameCaptor.getAllValues()).contains("traceId");
    assertThat(valueCaptor.getValue()).isNotNull();
    verify(chain).doFilter(request, response);
    assertThat(MDC.get("traceId")).isNull();
  }
}
