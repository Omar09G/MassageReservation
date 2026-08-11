package com.massagereservation.backend.dto.response;

import java.util.HashMap;
import lombok.Builder;

@Builder
public record TherapistRefResponse(
    Long userId,
    String email,
    String firstName,
    String lastName,
    HashMap<String, String> details) {}
