package com.poultrysaas.broker.dto;

import com.poultrysaas.common.entity.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BrokerUpdateRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 50) String phone,
        String address,
        @NotNull Status status,
        @Size(max = 1000) String notes) {
}
