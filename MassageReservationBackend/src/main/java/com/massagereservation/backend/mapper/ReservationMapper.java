package com.massagereservation.backend.mapper;

import com.massagereservation.backend.dto.response.ReservationResponse;
import com.massagereservation.backend.entity.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    @Mapping(target = "customerUserId", source = "customerUser.userId")
    @Mapping(target = "therapistUserId", source = "therapistUser.userId")
    @Mapping(target = "reservationStatusCode", source = "reservationStatus.code")
    ReservationResponse toResponse(Reservation reservation);
}
