package com.poultrysaas.voucher.repository;

import com.poultrysaas.voucher.entity.VoucherItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoucherItemRepository extends JpaRepository<VoucherItem, Long> {

    List<VoucherItem> findByOrganizationIdAndVoucherId(Long organizationId, Long voucherId);

    void deleteByOrganizationIdAndVoucherId(Long organizationId, Long voucherId);
}
