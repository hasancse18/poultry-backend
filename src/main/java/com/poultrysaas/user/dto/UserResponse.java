package com.poultrysaas.user.dto;

import com.poultrysaas.common.entity.Status;
import java.time.Instant;
import java.util.Set;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        String phone,
        Long organizationId,
        Long dealerId,
        Long farmerId,
        Set<String> roles,
        Status status,
        Instant createdAt,
        Instant updatedAt) {
}
