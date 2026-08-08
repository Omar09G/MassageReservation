package com.massagereservation.backend.mapper;

import com.massagereservation.backend.dto.response.TherapistAvailabilityResponse;
import com.massagereservation.backend.entity.TherapistAvailability;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TherapistAvailabilityMapper {

    @Mapping(target = "dayOfWeekId", source = "dayOfWeek.dayOfWeekId")
    @Mapping(target = "dayCode", source = "dayOfWeek.code")
    @Mapping(target = "serviceLocationTypeCode", source = "serviceLocationType.code")
    TherapistAvailabilityResponse toResponse(TherapistAvailability availability);
}
