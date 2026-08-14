package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.dto.request.CatalogUpsertRequest;
import com.massagereservation.backend.dto.response.CatalogItemResponse;
import com.massagereservation.backend.entity.MassageCategoryCatalog;
import com.massagereservation.backend.entity.UserTypeCatalog;
import com.massagereservation.backend.enums.CatalogType;
import com.massagereservation.backend.exception.BusinessException;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.repository.MassageCategoryCatalogRepository;
import com.massagereservation.backend.repository.UserTypeCatalogRepository;
import com.massagereservation.backend.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CatalogServiceImplTest {

  @Mock private UserTypeCatalogRepository userTypeCatalogRepository;
  @Mock private MassageCategoryCatalogRepository massageCategoryCatalogRepository;
  @Mock private RateLimitService rateLimitService;
  @Mock private HttpServletRequest httpRequest;

  @InjectMocks private CatalogServiceImpl service;

  @Test
  void listCatalog_returnsUserTypes() {
    UserTypeCatalog userType = new UserTypeCatalog();
    userType.setUserTypeId(1L);
    userType.setCode("CUSTOMER");
    userType.setName("Cliente");
    userType.setActive(true);

    when(userTypeCatalogRepository.findAll()).thenReturn(List.of(userType));

    List<CatalogItemResponse> result = service.listCatalog(CatalogType.USER_TYPE, httpRequest);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).code()).isEqualTo("CUSTOMER");
    assertThat(result.get(0).name()).isEqualTo("Cliente");
    assertThat(result.get(0).active()).isTrue();
  }

  @Test
  void create_validMassageCategory_persistsAndMaps() {
    CatalogUpsertRequest request =
        new CatalogUpsertRequest("RELAX", "Relajante", "desc", true, null, null, null);
    MassageCategoryCatalog saved = new MassageCategoryCatalog();
    saved.setMassageCategoryId(5L);
    saved.setCode("RELAX");
    saved.setName("Relajante");
    saved.setDescription("desc");
    saved.setActive(true);

    when(massageCategoryCatalogRepository.save(any(MassageCategoryCatalog.class)))
        .thenReturn(saved);

    CatalogItemResponse result = service.create(CatalogType.MASSAGE_CATEGORY, request, "trace-1");

    assertThat(result.id()).isEqualTo(5L);
    assertThat(result.code()).isEqualTo("RELAX");
    verify(massageCategoryCatalogRepository).save(any(MassageCategoryCatalog.class));
  }

  @Test
  void create_missingRequiredCode_throwsBusinessException() {
    CatalogUpsertRequest request =
        new CatalogUpsertRequest(null, "Relajante", "desc", true, null, null, null);

    assertThatThrownBy(() -> service.create(CatalogType.MASSAGE_CATEGORY, request, "trace-1"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("code");

    verify(massageCategoryCatalogRepository, never()).save(any());
  }

  @Test
  void update_existingEntity_appliesChanges() {
    MassageCategoryCatalog existing = new MassageCategoryCatalog();
    existing.setMassageCategoryId(5L);
    existing.setCode("RELAX");
    existing.setName("Relajante");

    when(massageCategoryCatalogRepository.findById(5L)).thenReturn(Optional.of(existing));
    when(massageCategoryCatalogRepository.save(any(MassageCategoryCatalog.class)))
        .thenReturn(existing);

    CatalogUpsertRequest request =
        new CatalogUpsertRequest("SPORT", "Deportivo", "nuevo", false, null, null, null);
    CatalogItemResponse result =
        service.update(CatalogType.MASSAGE_CATEGORY, 5L, request, "trace-1");

    assertThat(result.code()).isEqualTo("SPORT");
    assertThat(result.name()).isEqualTo("Deportivo");
    assertThat(result.active()).isFalse();
  }

  @Test
  void update_nonExistentEntity_throwsNotFound() {
    when(massageCategoryCatalogRepository.findById(99L)).thenReturn(Optional.empty());

    CatalogUpsertRequest request =
        new CatalogUpsertRequest("SPORT", "Deportivo", "nuevo", true, null, null, null);

    assertThatThrownBy(() -> service.update(CatalogType.MASSAGE_CATEGORY, 99L, request, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void delete_existingEntity_delegatesToRepository() {
    MassageCategoryCatalog existing = new MassageCategoryCatalog();
    existing.setMassageCategoryId(5L);

    when(massageCategoryCatalogRepository.findById(5L)).thenReturn(Optional.of(existing));

    service.delete(CatalogType.MASSAGE_CATEGORY, 5L, "trace-1");

    verify(massageCategoryCatalogRepository).delete(existing);
  }

  @Test
  void delete_nonExistentEntity_throwsNotFound() {
    when(massageCategoryCatalogRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.delete(CatalogType.MASSAGE_CATEGORY, 99L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void listCatalog_rateLimitIsChecked() {
    UserTypeCatalog userType = new UserTypeCatalog();
    userType.setUserTypeId(1L);
    userType.setCode("CUSTOMER");

    when(httpRequest.getRemoteAddr()).thenReturn("127.0.0.1");
    when(userTypeCatalogRepository.findAll()).thenReturn(List.of(userType));

    service.listCatalog(CatalogType.USER_TYPE, httpRequest);

    verify(rateLimitService).checkCatalogListLimit("catalog_user_type", "127.0.0.1");
  }
}
