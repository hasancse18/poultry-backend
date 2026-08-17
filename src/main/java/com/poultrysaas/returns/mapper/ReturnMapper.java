package com.poultrysaas.returns.mapper;

import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.returns.dto.ReturnItemResponse;
import com.poultrysaas.returns.dto.ReturnResponse;
import com.poultrysaas.returns.entity.ReturnRequest;
import com.poultrysaas.returns.entity.ReturnRequestItem;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ReturnMapper {

    private final ProductRepository productRepository;

    public ReturnMapper(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ReturnResponse toResponse(ReturnRequest request, List<ReturnRequestItem> items,
                                     String farmerName, String dealerName) {
        List<ReturnItemResponse> itemResponses = items.stream()
                .map(this::toItemResponse)
                .toList();
        BigDecimal total = items.stream()
                .map(ReturnRequestItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ReturnResponse(
                request.getId(),
                request.getOrganizationId(),
                request.getFarmerId(),
                farmerName,
                request.getDealerId(),
                dealerName,
                request.getReturnNumber(),
                request.getStatus(),
                request.getReturnDate(),
                itemResponses,
                total,
                request.getNotes(),
                request.getCreatedAt(),
                request.getUpdatedAt(),
                request.getReversalOfId(),
                request.getReversalReason(),
                request.getReversedAt(),
                request.getReversedBy());
    }

    public ReturnItemResponse toItemResponse(ReturnRequestItem item) {
        String productName = productRepository.findByOrganizationIdAndId(
                        item.getOrganizationId(), item.getProductId())
                .map(Product::getName).orElse(null);
        return new ReturnItemResponse(
                item.getId(),
                item.getProductId(),
                productName,
                item.getQuantity(),
                item.getUnitPrice(),
                item.getAmount(),
                item.getReason());
    }
}
