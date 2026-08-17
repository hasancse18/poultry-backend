package com.poultrysaas.salelot.dto;

import com.poultrysaas.salelot.entity.BuyerType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SaleLotCreateRequest(
        @NotNull Long batchId,
        @Size(max = 50) String serialNumber,
        @NotNull @DecimalMin("0.01") BigDecimal pieces,
        @NotNull @DecimalMin("0.01") BigDecimal weight,
        @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
        @NotNull LocalDate saleDate,
        @NotNull BuyerType buyerType,
        @Size(max = 150) String buyerName,
        @Size(max = 50) String buyerPhone,
        @Size(max = 1000) String notes) {
}
