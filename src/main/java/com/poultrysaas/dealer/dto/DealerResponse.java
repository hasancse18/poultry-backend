package com.poultrysaas.dealer.dto;

import com.poultrysaas.common.entity.Status;
import java.math.BigDecimal;
import java.time.Instant;

public record DealerResponse(
        Long id,
        Long organizationId,
        String name,
        String phone,
        String address,
        String nid,
        String shopName,
        BigDecimal creditLimit,
        Status status,
        Long userId,
        String username,
        String email,
        Instant createdAt,
        Instant updatedAt) {
}
