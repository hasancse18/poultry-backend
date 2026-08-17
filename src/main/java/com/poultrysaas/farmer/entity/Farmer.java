package com.poultrysaas.farmer.entity;

import com.poultrysaas.common.audit.BaseEntity;
import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.entity.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "farmers")
@Getter
@Setter
public class Farmer extends BaseEntity implements TenantScoped {

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "dealer_id", nullable = false)
    private Long dealerId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 50)
    private String phone;

    @Column(columnDefinition = "text")
    private String address;

    @Column(length = 150)
    private String village;

    @Column(length = 50)
    private String nid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.ACTIVE;
}
