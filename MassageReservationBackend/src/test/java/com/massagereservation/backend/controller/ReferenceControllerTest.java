package com.massagereservation.backend.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.massagereservation.backend.controller.support.ControllerSliceTestSupport;
import com.massagereservation.backend.controller.support.MethodSecurityTestConfig;
import com.massagereservation.backend.controller.support.WithAuthenticatedUser;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.MassagePackage;
import com.massagereservation.backend.entity.MassageType;
import com.massagereservation.backend.entity.TherapistProfile;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.MassagePackageRepository;
import com.massagereservation.backend.repository.MassageTypeRepository;
import com.massagereservation.backend.repository.TherapistProfileRepository;
import com.massagereservation.backend.security.filter.JwtAuthenticationFilter;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = ReferenceController.class,
    excludeFilters =
        @ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = JwtAuthenticationFilter.class))
@Import(MethodSecurityTestConfig.class)
class ReferenceControllerTest extends ControllerSliceTestSupport {

  @Autowired private MockMvc mockMvc;

  @MockBean private MassageTypeRepository massageTypeRepository;
  @MockBean private MassagePackageRepository massagePackageRepository;
  @MockBean private AppUserRepository appUserRepository;
  @MockBean private TherapistProfileRepository therapistProfileRepository;

  @Test
  @WithAuthenticatedUser(
      authorities = {"CATALOGS.READ"},
      permissions = {"CATALOGS.READ"})
  void massageTypesReturnsList() throws Exception {
    MassageType type = new MassageType();
    type.setMassageTypeId(1L);
    type.setCode("SWEDISH");
    type.setName("Swedish Massage");
    type.setDescription("Relaxing massage");
    type.setDurationMinutes((short) 60);
    type.setLocalPrice(new BigDecimal("50.00"));
    type.setHomeServiceExtraPct(new BigDecimal("10.00"));
    type.setCurrencyCode("USD");
    type.setAllowsLocalService(true);
    type.setAllowsHomeService(true);
    type.setActive(true);
    when(massageTypeRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(type));

    mockMvc
        .perform(get("/api/v1/reference/massage-types"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data[0].code").value("SWEDISH"))
        .andExpect(jsonPath("$.data[0].durationMinutes").value(60))
        .andExpect(jsonPath("$.data[0].localPrice").value(50.00))
        .andExpect(jsonPath("$.data[0].currencyCode").value("USD"))
        .andExpect(jsonPath("$.data[0].active").value(true));
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"CATALOGS.READ"},
      permissions = {"CATALOGS.READ"})
  void massagePackagesReturnsList() throws Exception {
    MassagePackage pkg = new MassagePackage();
    pkg.setMassagePackageId(2L);
    pkg.setCode("RELAX-PKG");
    pkg.setName("Relax Package");
    pkg.setDescription("A relaxing package");
    pkg.setTotalDurationMinutes((short) 120);
    pkg.setLocalPrice(new BigDecimal("90.00"));
    pkg.setHomeServiceExtraPct(new BigDecimal("10.00"));
    pkg.setCurrencyCode("USD");
    pkg.setAllowsLocalService(true);
    pkg.setAllowsHomeService(false);
    pkg.setActive(true);
    when(massagePackageRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(pkg));

    mockMvc
        .perform(get("/api/v1/reference/massage-packages"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].massagePackageId").value(2))
        .andExpect(jsonPath("$.data[0].code").value("RELAX-PKG"))
        .andExpect(jsonPath("$.data[0].totalDurationMinutes").value(120))
        .andExpect(jsonPath("$.data[0].allowsHomeService").value(false));
  }

  @Test
  @WithAuthenticatedUser(
      authorities = {"CATALOGS.READ"},
      permissions = {"CATALOGS.READ"})
  void therapistsReturnsListWithDetails() throws Exception {
    AppUser user = new AppUser();
    user.setUserId(5L);
    user.setEmail("therapist@example.com");
    user.setFirstName("Jane");
    user.setLastName("Smith");
    when(appUserRepository.findByUserType_CodeAndActiveTrueOrderByFirstNameAsc("THERAPIST"))
        .thenReturn(List.of(user));

    TherapistProfile profile = new TherapistProfile();
    profile.setProfessionalLicense("LIC-123");
    profile.setCanHomeService(true);
    profile.setCanLocalService(true);
    profile.setHomeServiceExtraPct(15.0);
    profile.setBaseCurrencyCode("USD");
    profile.setBiography("Experienced therapist");
    when(therapistProfileRepository.findByUserUserId(5L)).thenReturn(profile);

    mockMvc
        .perform(get("/api/v1/reference/therapists"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].userId").value(5))
        .andExpect(jsonPath("$.data[0].email").value("therapist@example.com"))
        .andExpect(jsonPath("$.data[0].firstName").value("Jane"))
        .andExpect(jsonPath("$.data[0].details.professionalLicense").value("LIC-123"))
        .andExpect(jsonPath("$.data[0].details.canHomeService").value("true"))
        .andExpect(jsonPath("$.data[0].details.baseCurrencyCode").value("USD"));
  }
}
