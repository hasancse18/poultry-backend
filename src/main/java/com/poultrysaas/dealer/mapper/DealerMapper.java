package com.poultrysaas.dealer.mapper;

import com.poultrysaas.dealer.dto.DealerCreateRequest;
import com.poultrysaas.dealer.dto.DealerResponse;
import com.poultrysaas.dealer.dto.DealerUpdateRequest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class DealerMapper {

    public Dealer toEntity(DealerCreateRequest request) {
        Dealer dealer = new Dealer();
        apply(request.name(), request.phone(), request.address(), request.nid(), request.shopName(),
                request.creditLimit(), dealer);
        return dealer;
    }

    public void update(Dealer dealer, DealerUpdateRequest request) {
        apply(request.name(), request.phone(), request.address(), request.nid(), request.shopName(),
                request.creditLimit(), dealer);
        dealer.setStatus(request.status());
    }

    private void apply(String name, String phone, String address, String nid, String shopName,
                       java.math.BigDecimal creditLimit, Dealer dealer) {
        dealer.setName(name);
        dealer.setPhone(phone);
        dealer.setAddress(address);
        dealer.setNid(nid);
        dealer.setShopName(shopName);
        dealer.setCreditLimit(creditLimit);
    }

    public DealerResponse toResponse(Dealer dealer) {
        return toResponse(dealer, null);
    }

    public DealerResponse toResponse(Dealer dealer, User user) {
        return new DealerResponse(
                dealer.getId(),
                dealer.getOrganizationId(),
                dealer.getName(),
                dealer.getPhone(),
                dealer.getAddress(),
                dealer.getNid(),
                dealer.getShopName(),
                dealer.getCreditLimit(),
                dealer.getStatus(),
                user != null ? user.getId() : null,
                user != null ? user.getUsername() : null,
                user != null ? user.getEmail() : null,
                dealer.getCreatedAt(),
                dealer.getUpdatedAt());
    }
}
