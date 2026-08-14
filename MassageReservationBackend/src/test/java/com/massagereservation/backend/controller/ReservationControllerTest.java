package com.massagereservation.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.massagereservation.backend.controller.support.ControllerSliceTestSupport;
import com.massagereservation.backend.controller.support.MethodSecurityTestConfig;
import com.massagereservation.backend.controller.support.WithAuthenticatedUser;
import com.massagereservation.backend.dto.request.ReservationCreateRequest;
import com.massagereservation.backend.dto.request.ReservationStatusChangeRequest;
import com.massagereservation.backend.dto.response.ReservationResponse;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import com.massagereservation.backend.service.reservation.ReservationService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = ReservationController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class ReservationControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private ReservationService reservationService;

  private ReservationResponse reservation() {
    return ReservationResponse.builder()
        .reservationId(42L)
        .folio("RSV-0001")
        .customerUserId(1L)
        .therapistUserId(2L)
        .reservationStatusCode("PENDING")
        .scheduledStartAtLocal(LocalDateTime.of(2030, 1, 1, 10, 0))
        .scheduledEndAtLocal(LocalDateTime.of(2030, 1, 1, 11, 0))
        .totalPrice(new BigDecimal("60.00"))
        .build();
  }

  @Test
  @WithAuthenticatedUser(
      userId = 1,
      authorities = {"RESERVATIONS.CREATE"},
      permissions = {"RESERVATIONS.CREATE"})
  void createReturnsReservation() throws Exception {
    when(reservationService.createReservation(
            any(Long.class), any(ReservationCreateRequest.class), any()))
        .thenReturn(reservation());

    mockMvc
        .perform(
            post("/api/v1/reservations")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "therapistUserId": 2,
                      "serviceLocationTypeCode": "LOCAL",
                      "scheduledStartAtLocal": "2030-01-01T10:00:00",
                      "scheduledEndAtLocal": "2030-01-01T11:00:00"
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Reservation created"))
        .andExpect(jsonPath("$.data.reservationId").value(42))
        .andExpect(jsonPath("$.data.folio").value("RSV-0001"))
        .andExpect(jsonPath("$.data.reservationStatusCode").value("PENDING"));
  }

  @Test
  @WithAuthenticatedUser(
      userId = 1,
      authorities = {"RESERVATIONS.CREATE"},
      permissions = {"RESERVATIONS.CREATE"})
  void createWithInvalidBodyReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/reservations")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "therapistUserId": 2,
                      "serviceLocationTypeCode": "",
                      "scheduledStartAtLocal": "2030-01-01T10:00:00",
                      "scheduledEndAtLocal": "2030-01-01T11:00:00"
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Datos de entrada inválidos"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors[0].field").value("serviceLocationTypeCode"));
  }

  @Test
  @WithAuthenticatedUser(
      userId = 1,
      authorities = {"RESERVATIONS.VIEW_OWN"},
      permissions = {"RESERVATIONS.VIEW_OWN"})
  void myReservationsReturnsPageWithHeaders() throws Exception {
    Page<ReservationResponse> page =
        new PageImpl<>(List.of(reservation()), PageRequest.of(0, 20), 1);
    when(reservationService.listForCustomer(eq(1L), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/reservations/me"))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Page-Number", "0"))
        .andExpect(header().string("X-Page-Size", "20"))
        .andExpect(header().string("X-Total-Elements", "1"))
        .andExpect(header().string("X-Total-Pages", "1"))
        .andExpect(jsonPath("$.message").value("Reservations consulted"))
        .andExpect(jsonPath("$.data[0].folio").value("RSV-0001"))
        .andExpect(jsonPath("$.data[0].totalPrice").value(60.00));
  }

  @Test
  @WithAuthenticatedUser(
      userId = 2,
      authorities = {"RESERVATIONS.APPROVE"},
      permissions = {"RESERVATIONS.APPROVE"})
  void assignedReservationsReturnsPageWithHeaders() throws Exception {
    Page<ReservationResponse> page =
        new PageImpl<>(List.of(reservation()), PageRequest.of(0, 20), 1);
    when(reservationService.listForTherapist(eq(2L), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/reservations/assigned"))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Page-Number", "0"))
        .andExpect(header().string("X-Page-Size", "20"))
        .andExpect(header().string("X-Total-Elements", "1"))
        .andExpect(header().string("X-Total-Pages", "1"))
        .andExpect(jsonPath("$.message").value("Assigned reservations consulted"))
        .andExpect(jsonPath("$.data[0].reservationId").value(42));
  }

  @Test
  @WithAuthenticatedUser(
      userId = 1,
      authorities = {"RESERVATIONS.APPROVE"},
      permissions = {"RESERVATIONS.APPROVE"})
  void updateStatusReturnsUpdatedReservation() throws Exception {
    when(reservationService.updateStatus(
            any(Long.class), any(Long.class), any(ReservationStatusChangeRequest.class), any()))
        .thenReturn(reservation());

    mockMvc
        .perform(
            put("/api/v1/reservations/42/status")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"statusCode":"CONFIRMED","therapistNotes":"ok"}
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Reservation status updated"))
        .andExpect(jsonPath("$.data.reservationId").value(42));
  }
}
