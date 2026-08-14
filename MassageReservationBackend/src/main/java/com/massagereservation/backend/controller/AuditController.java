package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.response.AuditEventResponse;
import com.massagereservation.backend.service.impl.AuditService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
public class AuditController {

  private final AuditService auditService;

  @GetMapping
  @PreAuthorize("hasAuthority('AUDIT.VIEW_ALL') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<List<AuditEventResponse>> list(
      @RequestParam(name = "page", defaultValue = "0") int page,
      @RequestParam(name = "size", defaultValue = "100") int size,
      HttpServletRequest httpRequest,
      HttpServletResponse httpResponse) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    Page<AuditEventResponse> result = auditService.list(page, size);
    httpResponse.setHeader("X-Page-Number", String.valueOf(result.getNumber()));
    httpResponse.setHeader("X-Page-Size", String.valueOf(result.getSize()));
    httpResponse.setHeader("X-Total-Elements", String.valueOf(result.getTotalElements()));
    httpResponse.setHeader("X-Total-Pages", String.valueOf(result.getTotalPages()));
    return ApiResponse.success(GenericMessageCode.AUDIT_CONSULTED, result.getContent(), traceId);
  }
}
