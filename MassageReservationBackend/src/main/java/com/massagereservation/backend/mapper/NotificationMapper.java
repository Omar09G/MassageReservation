package com.massagereservation.backend.mapper;

import com.massagereservation.backend.dto.response.NotificationResponse;
import com.massagereservation.backend.entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

  @Mapping(target = "reservationId", source = "reservation.reservationId")
  @Mapping(target = "senderUserId", source = "senderUser.userId")
  @Mapping(target = "recipientUserId", source = "recipientUser.userId")
  @Mapping(target = "therapistUserId", source = "therapistUser.userId")
  @Mapping(target = "customerUserId", source = "customerUser.userId")
  @Mapping(target = "channelCode", source = "channel.code")
  @Mapping(target = "statusCode", source = "status.code")
  NotificationResponse toResponse(Notification notification);
}
