package com.massagereservation.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.massagereservation.backend.controller.support.ControllerSliceTestSupport;
import com.massagereservation.backend.controller.support.MethodSecurityTestConfig;
import com.massagereservation.backend.controller.support.WithAuthenticatedUser;
import com.massagereservation.backend.dto.request.CatalogUpsertRequest;
import com.massagereservation.backend.dto.response.CatalogItemResponse;
import com.massagereservation.backend.enums.CatalogType;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import com.massagereservation.backend.service.catalog.CatalogService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = CatalogController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class CatalogControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private CatalogService catalogService;

  private CatalogItemResponse item() {
    return CatalogItemResponse.builder()
        .id(10L)
        .code("CLIENT")
        .name("Client")
        .description("Client user type")
        .active(true)
        .build();
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"CATALOGS.READ"},
      permissions = {"CATALOGS.READ"})
  void listReturnsCatalogItems() throws Exception {
    when(catalogService.listCatalog(any(CatalogType.class), any())).thenReturn(List.of(item()));

    mockMvc
        .perform(get("/api/v1/catalogs/USER_TYPE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Catalog consulted"))
        .andExpect(jsonPath("$.data[0].code").value("CLIENT"))
        .andExpect(jsonPath("$.data[0].name").value("Client"))
        .andExpect(jsonPath("$.traceId").isNotEmpty());
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void createReturnsCreatedItem() throws Exception {
    when(catalogService.create(any(CatalogType.class), any(CatalogUpsertRequest.class), any()))
        .thenReturn(item());

    mockMvc
        .perform(
            post("/api/v1/catalogs/USER_TYPE")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"code":"CLIENT","name":"Client","active":true}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Catalog created"))
        .andExpect(jsonPath("$.data.id").value(10))
        .andExpect(jsonPath("$.data.active").value(true));

    verify(catalogService).create(any(CatalogType.class), any(CatalogUpsertRequest.class), any());
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void updateReturnsUpdatedItem() throws Exception {
    when(catalogService.update(
            any(CatalogType.class), any(Long.class), any(CatalogUpsertRequest.class), any()))
        .thenReturn(item());

    mockMvc
        .perform(
            put("/api/v1/catalogs/USER_TYPE/10")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"code":"CLIENT","name":"Client","active":true}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Catalog updated"))
        .andExpect(jsonPath("$.data.id").value(10));
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void deleteReturnsSuccess() throws Exception {
    mockMvc
        .perform(
            delete("/api/v1/catalogs/USER_TYPE/10")
                .with(SecurityMockMvcRequestPostProcessors.csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Catalog deleted"))
        .andExpect(jsonPath("$.data").doesNotExist());

    verify(catalogService).delete(any(CatalogType.class), any(Long.class), any());
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void createWithMalformedBodyReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/catalogs/USER_TYPE")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Cuerpo de la solicitud no válido"))
        .andExpect(jsonPath("$.status").value(400));
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"CATALOGS.READ"},
      permissions = {"CATALOGS.READ"})
  void createWithoutAdminAuthorityReturnsForbidden() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/catalogs/USER_TYPE")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"code":"CLIENT","name":"Client","active":true}
                    """))
        .andExpect(status().isForbidden())
        .andExpect(header().exists("X-Trace-Id"));
  }
}
