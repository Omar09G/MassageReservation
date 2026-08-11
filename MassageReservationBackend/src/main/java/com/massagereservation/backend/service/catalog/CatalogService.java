package com.massagereservation.backend.service.catalog;

import com.massagereservation.backend.dto.request.CatalogUpsertRequest;
import com.massagereservation.backend.dto.response.CatalogItemResponse;
import com.massagereservation.backend.enums.CatalogType;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

public interface CatalogService {

  List<CatalogItemResponse> listCatalog(CatalogType type, HttpServletRequest httpRequest);

  CatalogItemResponse create(CatalogType type, CatalogUpsertRequest request, String traceId);

  CatalogItemResponse update(
      CatalogType type, Long itemId, CatalogUpsertRequest request, String traceId);

  void delete(CatalogType type, Long itemId, String traceId);
}
