package com.poultrysaas.farmer.mapper;

import com.poultrysaas.farmer.dto.FarmerCreateRequest;
import com.poultrysaas.farmer.dto.FarmerResponse;
import com.poultrysaas.farmer.dto.FarmerUpdateRequest;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class FarmerMapper {

    public Farmer toEntity(FarmerCreateRequest request) {
        Farmer farmer = new Farmer();
        apply(request.dealerId(), request.name(), request.phone(), request.address(), request.village(),
                request.nid(), farmer);
        return farmer;
    }

    public void update(Farmer farmer, FarmerUpdateRequest request) {
        apply(request.dealerId(), request.name(), request.phone(), request.address(), request.village(),
                request.nid(), farmer);
        farmer.setStatus(request.status());
    }

    private void apply(Long dealerId, String name, String phone, String address, String village,
                       String nid, Farmer farmer) {
        farmer.setDealerId(dealerId);
        farmer.setName(name);
        farmer.setPhone(phone);
        farmer.setAddress(address);
        farmer.setVillage(village);
        farmer.setNid(nid);
    }

    public FarmerResponse toResponse(Farmer farmer) {
        return toResponse(farmer, null);
    }

    public FarmerResponse toResponse(Farmer farmer, User user) {
        return new FarmerResponse(
                farmer.getId(),
                farmer.getOrganizationId(),
                farmer.getDealerId(),
                farmer.getName(),
                farmer.getPhone(),
                farmer.getAddress(),
                farmer.getVillage(),
                farmer.getNid(),
                farmer.getStatus(),
                user != null ? user.getId() : null,
                user != null ? user.getUsername() : null,
                user != null ? user.getEmail() : null,
                farmer.getCreatedAt(),
                farmer.getUpdatedAt());
    }
}
