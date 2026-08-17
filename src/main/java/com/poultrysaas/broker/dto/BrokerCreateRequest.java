package com.poultrysaas.broker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BrokerCreateRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 50) String phone,
        String address,
        @Size(max = 1000) String notes) {
}
