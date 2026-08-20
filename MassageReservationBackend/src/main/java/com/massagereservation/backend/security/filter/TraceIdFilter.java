package com.massagereservation.backend.security.filter;

import com.massagereservation.backend.util.TraceIdUtils;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class TraceIdFilter extends OncePerRequestFilter {

  private final ObjectProvider<Tracer> tracerProvider;

  public TraceIdFilter(ObjectProvider<Tracer> tracerProvider) {
    this.tracerProvider = tracerProvider;
  }

  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain)
      throws ServletException, IOException {
    // Prioriza el traceId de OpenTelemetry/Micrometer para que el header X-Trace-Id
    // coincida con la traza distribuida (W3C traceparent) de extremo a extremo.
    String traceId = otelTraceId();
    if (traceId == null) {
      traceId = TraceIdUtils.getOrCreate(request);
    }
    response.setHeader("X-Trace-Id", traceId);
    MDC.put("traceId", traceId);
    try {
      filterChain.doFilter(request, response);
    } finally {
      MDC.remove("traceId");
    }
  }

  private String otelTraceId() {
    Tracer tracer = tracerProvider.getIfAvailable();
    if (tracer == null) {
      return null;
    }
    io.micrometer.tracing.Span currentSpan = tracer.currentSpan();
    if (currentSpan == null || currentSpan.context() == null) {
      return null;
    }
    String traceId = currentSpan.context().traceId();
    return traceId == null || traceId.isBlank() ? null : traceId;
  }
}
