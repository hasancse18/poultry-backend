package com.poultrysaas.productcategory.dto;

import com.poultrysaas.common.entity.Status;
import java.time.Instant;

public record ProductCategoryResponse(
        Long id,
        Long organizationId,
        String name,
        String code,
        Status status,
        Instant createdAt,
        Instant updatedAt) {
}
