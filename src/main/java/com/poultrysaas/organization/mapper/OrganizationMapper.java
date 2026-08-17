package com.poultrysaas.organization.mapper;

import com.poultrysaas.organization.dto.OrganizationCreateRequest;
import com.poultrysaas.organization.dto.OrganizationResponse;
import com.poultrysaas.organization.dto.OrganizationUpdateRequest;
import com.poultrysaas.organization.entity.Organization;
import org.springframework.stereotype.Component;

@Component
public class OrganizationMapper {

    public Organization toEntity(OrganizationCreateRequest request) {
        Organization organization = new Organization();
        organization.setName(request.name());
        organization.setCode(request.code());
        if (request.type() != null) {
            organization.setType(request.type());
        }
        organization.setContactName(request.contactName());
        organization.setContactEmail(request.contactEmail());
        organization.setContactPhone(request.contactPhone());
        organization.setAddress(request.address());
        return organization;
    }

    public void update(Organization organization, OrganizationUpdateRequest request) {
        organization.setName(request.name());
        organization.setCode(request.code());
        organization.setContactName(request.contactName());
        organization.setContactEmail(request.contactEmail());
        organization.setContactPhone(request.contactPhone());
        organization.setAddress(request.address());
    }

    public OrganizationResponse toResponse(Organization organization) {
        return toResponse(organization, null, null, null);
    }

    public OrganizationResponse toResponse(Organization organization, Long adminUserId,
                                           String adminUsername, Long dealerId) {
        return new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                organization.getCode(),
                organization.getType(),
                organization.getContactName(),
                organization.getContactEmail(),
                organization.getContactPhone(),
                organization.getAddress(),
                organization.getStatus(),
                adminUserId,
                adminUsername,
                dealerId,
                organization.getCreatedAt(),
                organization.getUpdatedAt());
    }
}
