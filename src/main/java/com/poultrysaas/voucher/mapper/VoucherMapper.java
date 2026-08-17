package com.poultrysaas.voucher.mapper;

import com.poultrysaas.voucher.dto.VoucherItemResponse;
import com.poultrysaas.voucher.dto.VoucherResponse;
import com.poultrysaas.voucher.entity.Voucher;
import com.poultrysaas.voucher.entity.VoucherItem;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class VoucherMapper {

    public VoucherResponse toResponse(Voucher voucher, List<VoucherItem> items) {
        List<VoucherItemResponse> itemResponses = items == null ? List.of()
                : items.stream().map(this::toItemResponse).toList();
        return new VoucherResponse(
                voucher.getId(),
                voucher.getOrganizationId(),
                voucher.getDealerId(),
                voucher.getFarmerId(),
                voucher.getVoucherNumber(),
                voucher.getVoucherDate(),
                voucher.getSubtotal(),
                voucher.getDiscount(),
                voucher.getTotalAmount(),
                voucher.getStatus(),
                itemResponses,
                voucher.getCreatedAt(),
                voucher.getUpdatedAt(),
                voucher.getReversalOfId(),
                voucher.getReversalReason(),
                voucher.getReversedAt(),
                voucher.getReversedBy());
    }

    public VoucherResponse toResponse(Voucher voucher) {
        return toResponse(voucher, List.of());
    }

    public VoucherItemResponse toItemResponse(VoucherItem item) {
        return new VoucherItemResponse(
                item.getId(),
                item.getProductId(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getAmount());
    }
}
