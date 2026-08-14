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
import com.massagereservation.backend.dto.request.TherapistAvailabilityRequest;
import com.massagereservation.backend.dto.response.TherapistAvailabilityResponse;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import com.massagereservation.backend.service.TherapistAvailabilityService;
import java.time.LocalDate;
import java.time.LocalTime;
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
    controllers = TherapistAvailabilityController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class TherapistAvailabilityControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private TherapistAvailabilityService therapistAvailabilityService;

  private TherapistAvailabilityResponse availability() {
    return TherapistAvailabilityResponse.builder()
        .therapistAvailabilityId(9L)
        .therapistUserId(3L)
        .dayOfWeekId(1L)
        .dayCode("MONDAY")
        .startTimeLocal(LocalTime.of(9, 0))
        .endTimeLocal(LocalTime.of(12, 0))
        .validFrom(LocalDate.of(2030, 1, 1))
        .validTo(LocalDate.of(2030, 12, 31))
        .serviceLocationTypeCode("LOCAL")
        .active(true)
        .build();
  }

  @Test
  @WithAuthenticatedUser(
      userId = 3,
      authorities = {"THERAPIST_AVAILABILITY.MANAGE"},
      permissions = {"THERAPIST_AVAILABILITY.MANAGE"})
  void createReturnsAvailability() throws Exception {
    when(therapistAvailabilityService.create(
            any(TherapistAvailabilityRequest.class), any(Long.class), any()))
        .thenReturn(availability());

    mockMvc
        .perform(
            post("/api/v1/therapists/availability")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "therapistUserId": 3,
                      "dayOfWeekId": 1,
                      "startTimeLocal": "09:00",
                      "endTimeLocal": "12:00",
                      "serviceLocationTypeCode": "LOCAL",
                      "active": true
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Availability created"))
        .andExpect(jsonPath("$.data.therapistAvailabilityId").value(9))
        .andExpect(jsonPath("$.data.dayCode").value("MONDAY"))
        .andExpect(jsonPath("$.data.serviceLocationTypeCode").value("LOCAL"));
  }

  @Test
  @WithAuthenticatedUser(
      userId = 3,
      authorities = {"THERAPIST_AVAILABILITY.MANAGE"},
      permissions = {"THERAPIST_AVAILABILITY.MANAGE"})
  void createWithInvalidBodyReturnsBadRequest() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/therapists/availability")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "therapistUserId": 3,
                      "dayOfWeekId": 1,
                      "serviceLocationTypeCode": "LOCAL"
                    }
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Datos de entrada inválidos"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  @WithAuthenticatedUser(
      userId = 3,
      authorities = {"THERAPIST_AVAILABILITY.MANAGE"},
      permissions = {"THERAPIST_AVAILABILITY.MANAGE"})
  void listReturnsPageWithHeaders() throws Exception {
    Page<TherapistAvailabilityResponse> page =
        new PageImpl<>(List.of(availability()), PageRequest.of(0, 50), 1);
    when(therapistAvailabilityService.listByTherapist(eq(3L), any())).thenReturn(page);

    mockMvc
        .perform(get("/api/v1/therapists/availability/3"))
        .andExpect(status().isOk())
        .andExpect(header().string("X-Page-Number", "0"))
        .andExpect(header().string("X-Page-Size", "50"))
        .andExpect(header().string("X-Total-Elements", "1"))
        .andExpect(header().string("X-Total-Pages", "1"))
        .andExpect(jsonPath("$.message").value("Availabilities consulted"))
        .andExpect(jsonPath("$.data[0].therapistAvailabilityId").value(9))
        .andExpect(jsonPath("$.data[0].startTimeLocal").value("09:00:00"));
  }

  @Test
  @WithAuthenticatedUser(
      userId = 3,
      authorities = {"ADMIN.MANAGE_ALL"},
      permissions = {"ADMIN.MANAGE_ALL"})
  void updateReturnsUpdatedAvailability() throws Exception {
    when(therapistAvailabilityService.update(
            any(Long.class), any(TherapistAvailabilityRequest.class), any(Long.class), any()))
        .thenReturn(availability());

    mockMvc
        .perform(
            put("/api/v1/therapists/availability/9")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "therapistUserId": 3,
                      "dayOfWeekId": 2,
                      "startTimeLocal": "10:00",
                      "endTimeLocal": "13:00",
                      "serviceLocationTypeCode": "LOCAL",
                      "active": true
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.message").value("Availability updated"))
        .andExpect(jsonPath("$.data.therapistAvailabilityId").value(9));
  }
}
