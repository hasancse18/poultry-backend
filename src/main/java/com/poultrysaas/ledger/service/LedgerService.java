package com.poultrysaas.ledger.service;

import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.ledger.dto.LedgerEntryResponse;
import com.poultrysaas.ledger.dto.OutstandingResponse;
import com.poultrysaas.ledger.entity.LedgerEntry;
import com.poultrysaas.ledger.entity.LedgerEntryType;
import com.poultrysaas.ledger.mapper.LedgerMapper;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.voucher.entity.Voucher;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerService {

    private final LedgerEntryRepository ledgerEntryRepository;
    private final FarmerRepository farmerRepository;
    private final LedgerMapper mapper;
    private final TenantAccessService tenantAccessService;

    public LedgerService(LedgerEntryRepository ledgerEntryRepository,
                         FarmerRepository farmerRepository,
                         LedgerMapper mapper,
                         TenantAccessService tenantAccessService) {
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.farmerRepository = farmerRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    /**
     * A POSTED voucher creates exactly one DEBIT for the farmer. The
     * (voucher_id) unique constraint on ledger_entries is the DB backstop that
     * prevents a duplicate ledger entry.
     */
    @Transactional
    public void recordVoucherDebit(Voucher voucher) {
        if (ledgerEntryRepository.existsByOrganizationIdAndVoucherId(voucher.getOrganizationId(), voucher.getId())) {
            throw new BusinessException("Ledger entry already exists for this voucher");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(voucher.getOrganizationId());
        entry.setFarmerId(voucher.getFarmerId());
        entry.setEntryType(LedgerEntryType.DEBIT);
        entry.setAmount(voucher.getTotalAmount());
        entry.setTransactionDate(voucher.getVoucherDate());
        entry.setVoucherId(voucher.getId());
        entry.setDescription("Voucher " + voucher.getVoucherNumber());
        ledgerEntryRepository.save(entry);
    }

    /**
     * A reversal voucher creates exactly one CREDIT for the farmer, cancelling
     * the DEBIT of the original voucher. Outstanding therefore returns to its
     * value before the original posting.
     */
    @Transactional
    public void recordVoucherCredit(Voucher reversalVoucher, String description) {
        if (ledgerEntryRepository.existsByOrganizationIdAndVoucherId(
                reversalVoucher.getOrganizationId(), reversalVoucher.getId())) {
            throw new BusinessException("Ledger entry already exists for this reversal voucher");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(reversalVoucher.getOrganizationId());
        entry.setFarmerId(reversalVoucher.getFarmerId());
        entry.setEntryType(LedgerEntryType.CREDIT);
        entry.setAmount(reversalVoucher.getTotalAmount());
        entry.setTransactionDate(reversalVoucher.getVoucherDate());
        entry.setVoucherId(reversalVoucher.getId());
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    /**
     * A farmer payment creates exactly one CREDIT. The (payment_id) unique
     * constraint on ledger_entries is the DB backstop.
     */
    @Transactional
    public void recordPaymentCredit(Long organizationId, Long farmerId, BigDecimal amount,
                                    LocalDate transactionDate, String description, Long paymentId) {
        if (ledgerEntryRepository.existsByOrganizationIdAndPaymentId(organizationId, paymentId)) {
            throw new BusinessException("Ledger entry already exists for this payment");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setFarmerId(farmerId);
        entry.setEntryType(LedgerEntryType.CREDIT);
        entry.setAmount(amount);
        entry.setTransactionDate(transactionDate);
        entry.setPaymentId(paymentId);
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    /**
     * A reversal payment creates exactly one DEBIT for the farmer, cancelling
     * the CREDIT of the original payment. Outstanding returns to its value
     * before the original payment.
     */
    @Transactional
    public void recordPaymentDebit(Long organizationId, Long farmerId, BigDecimal amount,
                                   LocalDate transactionDate, String description, Long paymentId) {
        if (ledgerEntryRepository.existsByOrganizationIdAndPaymentId(organizationId, paymentId)) {
            throw new BusinessException("Ledger entry already exists for this reversal payment");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setFarmerId(farmerId);
        entry.setEntryType(LedgerEntryType.DEBIT);
        entry.setAmount(amount);
        entry.setTransactionDate(transactionDate);
        entry.setPaymentId(paymentId);
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    /**
     * A farmer -> dealer poultry delivery credits the farmer for the delivered
     * value. The (sale_lot_id) unique constraint is the DB backstop.
     */
    @Transactional
    public void recordSaleLotCredit(Long organizationId, Long farmerId, BigDecimal amount,
                                    LocalDate transactionDate, String description, Long saleLotId) {
        if (ledgerEntryRepository.existsByOrganizationIdAndSaleLotId(organizationId, saleLotId)) {
            throw new BusinessException("Ledger entry already exists for this sale lot");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setFarmerId(farmerId);
        entry.setEntryType(LedgerEntryType.CREDIT);
        entry.setAmount(amount);
        entry.setTransactionDate(transactionDate);
        entry.setSaleLotId(saleLotId);
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    /**
     * A completed return credits the farmer the refunded value. The
     * (return_request_id) unique constraint is the DB backstop.
     */
    @Transactional
    public void recordReturnCredit(Long organizationId, Long farmerId, BigDecimal amount,
                                   LocalDate transactionDate, String description, Long returnRequestId) {
        if (ledgerEntryRepository.existsByOrganizationIdAndReturnRequestId(organizationId, returnRequestId)) {
            throw new BusinessException("Ledger entry already exists for this return");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setFarmerId(farmerId);
        entry.setEntryType(LedgerEntryType.CREDIT);
        entry.setAmount(amount);
        entry.setTransactionDate(transactionDate);
        entry.setReturnRequestId(returnRequestId);
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    /**
     * A reversal sale lot creates exactly one DEBIT for the farmer, cancelling
     * the CREDIT of the original delivery. Outstanding returns to its value
     * before the original posting.
     */
    @Transactional
    public void recordSaleLotReversalDebit(Long organizationId, Long farmerId, BigDecimal amount,
                                           LocalDate transactionDate, String description, Long saleLotId) {
        if (ledgerEntryRepository.existsByOrganizationIdAndSaleLotId(organizationId, saleLotId)) {
            throw new BusinessException("Ledger entry already exists for this reversal sale lot");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setFarmerId(farmerId);
        entry.setEntryType(LedgerEntryType.DEBIT);
        entry.setAmount(amount);
        entry.setTransactionDate(transactionDate);
        entry.setSaleLotId(saleLotId);
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    /**
     * A reversal return creates exactly one DEBIT for the farmer, cancelling the
     * CREDIT of the completed return.
     */
    @Transactional
    public void recordReturnReversalDebit(Long organizationId, Long farmerId, BigDecimal amount,
                                          LocalDate transactionDate, String description, Long returnRequestId) {
        if (ledgerEntryRepository.existsByOrganizationIdAndReturnRequestId(organizationId, returnRequestId)) {
            throw new BusinessException("Ledger entry already exists for this reversal return");
        }
        LedgerEntry entry = new LedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setFarmerId(farmerId);
        entry.setEntryType(LedgerEntryType.DEBIT);
        entry.setAmount(amount);
        entry.setTransactionDate(transactionDate);
        entry.setReturnRequestId(returnRequestId);
        entry.setDescription(description);
        ledgerEntryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public PageResponse<LedgerEntryResponse> ledger(Long farmerId, int page, int size, String sort) {
        Farmer farmer = findScopedFarmer(farmerId);
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "transactionDate,desc");
        Page<LedgerEntry> result = ledgerEntryRepository
                .findByOrganizationIdAndFarmerId(farmer.getOrganizationId(), farmerId, pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> statement(Long farmerId) {
        Farmer farmer = findScopedFarmer(farmerId);
        return ledgerEntryRepository
                .findByOrganizationIdAndFarmerIdOrderByTransactionDateAscIdAsc(farmer.getOrganizationId(), farmerId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OutstandingResponse outstanding(Long farmerId) {
        Farmer farmer = findScopedFarmer(farmerId);
        BigDecimal value = ledgerEntryRepository.outstanding(farmer.getOrganizationId(), farmerId);
        return new OutstandingResponse(farmerId, value == null ? BigDecimal.ZERO : value);
    }

    private Farmer findScopedFarmer(Long farmerId) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Farmer farmer = farmerRepository.findByOrganizationIdAndId(organizationId, farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        return farmer;
    }
}
