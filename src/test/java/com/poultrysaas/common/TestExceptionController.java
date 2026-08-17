package com.poultrysaas.common;

import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.InsufficientStockException;
import com.poultrysaas.common.exception.InvalidPaymentException;
import com.poultrysaas.common.exception.InvalidVoucherException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.exception.TenantAccessDeniedException;
import com.poultrysaas.common.exception.UnauthorizedException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test-exceptions")
public class TestExceptionController {

    @GetMapping("/not-found")
    public void notFound() {
        throw new ResourceNotFoundException("Dealer not found");
    }

    @GetMapping("/business")
    public void business() {
        throw new BusinessException("Cannot delete a dealer that has farmers");
    }

    @GetMapping("/unauthorized")
    public void unauthorized() {
        throw new UnauthorizedException("Invalid credentials");
    }

    @GetMapping("/forbidden")
    public void forbidden() {
        throw new ForbiddenException("You do not have permission");
    }

    @GetMapping("/insufficient-stock")
    public void insufficientStock() {
        throw new InsufficientStockException("Insufficient stock for product CHICK-001");
    }

    @GetMapping("/invalid-voucher")
    public void invalidVoucher() {
        throw new InvalidVoucherException("Voucher is already posted");
    }

    @GetMapping("/invalid-payment")
    public void invalidPayment() {
        throw new InvalidPaymentException("Payment exceeds outstanding balance");
    }

    @GetMapping("/tenant-denied")
    public void tenantDenied() {
        throw new TenantAccessDeniedException();
    }

    @GetMapping("/internal")
    public void internal() {
        throw new IllegalStateException("boom");
    }

    @PostMapping("/validate")
    public void validate(@RequestBody @Valid TestPayload payload) {
    }

    public record TestPayload(
            @NotBlank(message = "name must not be blank") String name,
            @NotNull(message = "amount must not be null") @Min(value = 1, message = "amount must be positive") BigDecimal amount) {
    }
}
