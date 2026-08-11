package com.massagereservation.backend.controller;

import com.massagereservation.backend.dto.common.ApiResponse;
import com.massagereservation.backend.dto.response.MassagePackageResponse;
import com.massagereservation.backend.dto.response.MassageTypeResponse;
import com.massagereservation.backend.dto.response.TherapistRefResponse;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.MassagePackageRepository;
import com.massagereservation.backend.repository.MassageTypeRepository;
import com.massagereservation.backend.repository.TherapistProfileRepository;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.TraceIdUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reference")
@RequiredArgsConstructor
public class ReferenceController {

  private final MassageTypeRepository massageTypeRepository;
  private final MassagePackageRepository massagePackageRepository;
  private final AppUserRepository appUserRepository;
  private final TherapistProfileRepository therapistProfileRepository;

  @GetMapping("/massage-types")
  @PreAuthorize("hasAuthority('CATALOGS.READ') or hasAuthority('ADMIN.MANAGE_ALL')")
  @Transactional(readOnly = true)
  public ApiResponse<List<MassageTypeResponse>> massageTypes(HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    List<MassageTypeResponse> items =
        massageTypeRepository.findByActiveTrueOrderByNameAsc().stream()
            .map(
                type ->
                    MassageTypeResponse.builder()
                        .massageTypeId(type.getMassageTypeId())
                        .categoryCode(
                            type.getMassageCategory() != null
                                ? type.getMassageCategory().getCode()
                                : null)
                        .code(type.getCode())
                        .name(type.getName())
                        .description(type.getDescription())
                        .durationMinutes(type.getDurationMinutes())
                        .localPrice(type.getLocalPrice())
                        .homeServiceExtraPct(type.getHomeServiceExtraPct())
                        .currencyCode(type.getCurrencyCode())
                        .allowsLocalService(type.getAllowsLocalService())
                        .allowsHomeService(type.getAllowsHomeService())
                        .active(type.getActive())
                        .build())
            .toList();
    return ApiResponse.success("Massage types consulted", items, traceId);
  }

  @GetMapping("/massage-packages")
  @PreAuthorize("hasAuthority('CATALOGS.READ') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<List<MassagePackageResponse>> massagePackages(HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    List<MassagePackageResponse> items =
        massagePackageRepository.findByActiveTrueOrderByNameAsc().stream()
            .map(
                pkg ->
                    MassagePackageResponse.builder()
                        .massagePackageId(pkg.getMassagePackageId())
                        .code(pkg.getCode())
                        .name(pkg.getName())
                        .description(pkg.getDescription())
                        .totalDurationMinutes(pkg.getTotalDurationMinutes())
                        .localPrice(pkg.getLocalPrice())
                        .homeServiceExtraPct(pkg.getHomeServiceExtraPct())
                        .currencyCode(pkg.getCurrencyCode())
                        .allowsLocalService(pkg.getAllowsLocalService())
                        .allowsHomeService(pkg.getAllowsHomeService())
                        .active(pkg.getActive())
                        .build())
            .toList();
    return ApiResponse.success("Massage packages consulted", items, traceId);
  }

  @GetMapping("/therapists")
  @PreAuthorize("hasAuthority('CATALOGS.READ') or hasAuthority('ADMIN.MANAGE_ALL')")
  public ApiResponse<List<TherapistRefResponse>> therapists(HttpServletRequest httpRequest) {
    String traceId = TraceIdUtils.getOrCreate(httpRequest);
    List<TherapistRefResponse> items =
        appUserRepository
            .findByUserType_CodeAndActiveTrueOrderByFirstNameAsc(
                GenericMessageCode.USER_TYPE_THERAPIST)
            .stream()
            .map(
                user -> {
                  HashMap<String, String> details = new HashMap<>();
                  var profile = therapistProfileRepository.findByUserUserId(user.getUserId());
                  if (profile != null) {
                    details.put("professionalLicense", profile.getProfessionalLicense());
                    details.put("canHomeService", String.valueOf(profile.getCanHomeService()));
                    details.put("canLocalService", String.valueOf(profile.getCanLocalService()));
                    details.put(
                        "homeServiceExtraPct", String.valueOf(profile.getHomeServiceExtraPct()));
                    details.put("baseCurrencyCode", profile.getBaseCurrencyCode());
                    details.put(
                        "biography", profile.getBiography() != null ? profile.getBiography() : "");
                    
                  }
                  return TherapistRefResponse.builder()
                      .userId(user.getUserId())
                      .email(user.getEmail())
                      .firstName(user.getFirstName())
                      .lastName(user.getLastName())
                      .details(details)
                      .build();
                })
            .toList();
    return ApiResponse.success("Therapists consulted", items, traceId);
  }
}
