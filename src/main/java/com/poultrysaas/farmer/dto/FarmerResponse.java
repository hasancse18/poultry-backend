package com.poultrysaas.farmer.dto;

import com.poultrysaas.common.entity.Status;
import java.time.Instant;

public record FarmerResponse(
        Long id,
        Long organizationId,
        Long dealerId,
        String name,
        String phone,
        String address,
        String village,
        String nid,
        Status status,
        Instant createdAt,
        Instant updatedAt) {
}
