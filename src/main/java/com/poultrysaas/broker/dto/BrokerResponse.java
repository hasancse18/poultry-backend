package com.poultrysaas.broker.dto;

import com.poultrysaas.common.entity.Status;
import java.time.Instant;

public record BrokerResponse(
        Long id,
        Long organizationId,
        String name,
        String phone,
        String address,
        Status status,
        String notes,
        Instant createdAt) {
}
