package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.request.CatalogUpsertRequest;
import com.massagereservation.backend.dto.response.CatalogItemResponse;
import com.massagereservation.backend.enums.CatalogType;
import com.massagereservation.backend.service.catalog.CatalogService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/catalogs")
@RequiredArgsConstructor
public class CatalogController {

  private final CatalogService catalogService;

  @GetMapping("/{type}")
  @PreAuthorize("hasAuthority('CATALOGS.READ') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<List<CatalogItemResponse>> list(
      @PathVariable("type") CatalogType type, HttpServletRequest httpRequest) {

    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.CATALOG_CONSULTED,
        catalogService.listCatalog(type, httpRequest),
        traceId);
  }

  @PostMapping("/{type}")
  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<CatalogItemResponse> create(
      @PathVariable("type") CatalogType type,
      @Valid @RequestBody CatalogUpsertRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.CATALOG_CREATED, catalogService.create(type, request, traceId), traceId);
  }

  @PutMapping("/{type}/{itemId}")
  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<CatalogItemResponse> update(
      @PathVariable("type") CatalogType type,
      @PathVariable Long itemId,
      @Valid @RequestBody CatalogUpsertRequest request,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    return ApiResponse.success(
        GenericMessageCode.CATALOG_UPDATED,
        catalogService.update(type, itemId, request, traceId),
        traceId);
  }

  @DeleteMapping("/{type}/{itemId}")
  @PreAuthorize("hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<Void> delete(
      @PathVariable("type") CatalogType type,
      @PathVariable Long itemId,
      HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    catalogService.delete(type, itemId, traceId);
    return ApiResponse.success(GenericMessageCode.CATALOG_DELETED, null, traceId);
  }
}
