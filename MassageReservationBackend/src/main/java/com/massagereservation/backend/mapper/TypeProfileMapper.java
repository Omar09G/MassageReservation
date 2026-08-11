package com.massagereservation.backend.mapper;

import com.massagereservation.backend.dto.response.CustomerProfileResponse;
import com.massagereservation.backend.dto.response.TherapistProfileResponse;
import com.massagereservation.backend.entity.CustomerProfile;
import com.massagereservation.backend.entity.TherapistProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TypeProfileMapper {
  @Mapping(
      target = "preferredNotificationChannelId",
      source = "preferredNotificationChannel.notificationChannelId")
  CustomerProfileResponse toCustomerProfileResponse(CustomerProfile customerProfile);

  @Mapping(target = "professionalLicense", source = "professionalLicense")
  @Mapping(target = "canHomeService", source = "canHomeService")
  @Mapping(target = "canLocalService", source = "canLocalService")
  @Mapping(target = "homeServiceExtraPct", source = "homeServiceExtraPct")
  @Mapping(target = "baseCurrencyCode", source = "baseCurrencyCode")
  @Mapping(target = "yearsOfExperience", source = "yearsOfExperience")
  @Mapping(target = "biography", source = "biography")
  @Mapping(target = "approvalRequired", source = "approvalRequired")
  @Mapping(target = "therapistUserId", source = "user.userId")
  TherapistProfileResponse toTherapistProfileResponse(TherapistProfile therapistProfile);
}
