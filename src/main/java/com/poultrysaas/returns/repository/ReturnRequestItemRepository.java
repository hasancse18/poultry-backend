package com.poultrysaas.returns.repository;

import com.poultrysaas.returns.entity.ReturnRequestItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReturnRequestItemRepository extends JpaRepository<ReturnRequestItem, Long> {

    List<ReturnRequestItem> findByOrganizationIdAndReturnRequestId(Long organizationId, Long returnRequestId);
}
