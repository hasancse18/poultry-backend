package com.poultrysaas.auth.dto;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.organization.entity.OrganizationType;
import java.util.Set;

public record MeResponse(
        Long id,
        String username,
        String fullName,
        String email,
        String phone,
        Long organizationId,
        OrganizationType organizationType,
        Long dealerId,
        Long farmerId,
        Set<String> roles,
        Status status) {
}

