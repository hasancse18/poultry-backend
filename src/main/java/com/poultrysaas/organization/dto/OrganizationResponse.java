package com.poultrysaas.organization.dto;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.organization.entity.OrganizationType;
import java.time.Instant;

public record OrganizationResponse(
        Long id,
        String name,
        String code,
        OrganizationType type,
        String contactName,
        String contactEmail,
        String contactPhone,
        String address,
        Status status,
        Long adminUserId,
        String adminUsername,
        Long dealerId,
        Instant createdAt,
        Instant updatedAt) {
}

