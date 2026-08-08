package com.massagereservation.backend.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

public record UserRoleAssignRequest(@NotEmpty Set<String> roleCodes) {
}
