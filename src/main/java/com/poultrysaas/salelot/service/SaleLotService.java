package com.poultrysaas.salelot.service;

import com.poultrysaas.batch.entity.BatchStatus;
import com.poultrysaas.batch.entity.FarmerBatch;
import com.poultrysaas.batch.repository.FarmerBatchRepository;
import com.poultrysaas.broker.entity.BrokerSale;
import com.poultrysaas.broker.repository.BrokerRepository;
import com.poultrysaas.broker.repository.BrokerSaleRepository;
import com.poultrysaas.broker.entity.Broker;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.ledger.service.LedgerService;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.reversal.entity.ReversalDocumentType;
import com.poultrysaas.reversal.entity.TransactionReversal;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.salelot.dto.SaleLotCreateRequest;
import com.poultrysaas.salelot.dto.SaleLotResponse;
import com.poultrysaas.salelot.entity.BuyerType;
import com.poultrysaas.salelot.entity.SaleLot;
import com.poultrysaas.salelot.entity.SaleLotStatus;
import com.poultrysaas.salelot.mapper.SaleLotMapper;
import com.poultrysaas.salelot.repository.SaleLotRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaleLotService {

    private final SaleLotRepository saleLotRepository;
    private final FarmerBatchRepository batchRepository;
    private final FarmerRepository farmerRepository;
    private final DealerRepository dealerRepository;
    private final BrokerRepository brokerRepository;
    private final BrokerSaleRepository brokerSaleRepository;
    private final OrganizationRepository organizationRepository;
    private final LedgerService ledgerService;
    private final TransactionReversalRepository reversalRepository;
    private final SaleLotMapper mapper;
    private final TenantAccessService tenantAccessService;

    public SaleLotService(SaleLotRepository saleLotRepository,
                          FarmerBatchRepository batchRepository,
                          FarmerRepository farmerRepository,
                          DealerRepository dealerRepository,
                          BrokerRepository brokerRepository,
                          BrokerSaleRepository brokerSaleRepository,
                          OrganizationRepository organizationRepository,
                          LedgerService ledgerService,
                          TransactionReversalRepository reversalRepository,
                          SaleLotMapper mapper,
                          TenantAccessService tenantAccessService) {
        this.saleLotRepository = saleLotRepository;
        this.batchRepository = batchRepository;
        this.farmerRepository = farmerRepository;
        this.dealerRepository = dealerRepository;
        this.brokerRepository = brokerRepository;
        this.brokerSaleRepository = brokerSaleRepository;
        this.organizationRepository = organizationRepository;
        this.ledgerService = ledgerService;
        this.reversalRepository = reversalRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    /**
     * Records a farmer poultry sale (to the assigned dealer or to an external
     * buyer) in one transaction: locks the batch, validates availability and
     * serial uniqueness, reduces the batch's current quantity and credits the
     * farmer's ledger for dealer deliveries. Any failure rolls back everything.
     */
    @Transactional
    public SaleLotResponse create(SaleLotCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        FarmerBatch batch = batchRepository.findByOrganizationIdAndIdForUpdate(organizationId, request.batchId())
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        tenantAccessService.assertFarmerAccess(batch.getFarmerId(), batch.getDealerId());
        assertRecordable(batch);
        validateQuantities(request);

        String serial = resolveSerial(organizationId, batch.getId(), request.serialNumber());
        validateAvailability(batch, request.pieces());

        SaleLot lot = new SaleLot();
        lot.setOrganizationId(organizationId);
        lot.setBatchId(batch.getId());
        lot.setFarmerId(batch.getFarmerId());
        lot.setDealerId(batch.getDealerId());
        lot.setSerialNumber(serial);
        lot.setPieces(request.pieces());
        lot.setWeight(request.weight());
        lot.setUnitPrice(request.unitPrice());
        lot.setTotalAmount(request.weight().multiply(request.unitPrice()));
        lot.setSaleDate(request.saleDate());
        lot.setBuyerType(request.buyerType());
        lot.setBuyerName(request.buyerName());
        lot.setBuyerPhone(request.buyerPhone());
        lot.setNotes(request.notes());
        if (request.buyerType() == BuyerType.DEALER) {
            lot.setStatus(SaleLotStatus.AVAILABLE);
        } else {
            validateExternalBuyer(request);
            lot.setStatus(SaleLotStatus.EXTERNAL);
        }

        batch.setCurrentQuantity(batch.getCurrentQuantity().subtract(request.pieces()));
        SaleLot saved = saleLotRepository.save(lot);

        if (saved.getBuyerType() == BuyerType.DEALER) {
            ledgerService.recordSaleLotCredit(
                    organizationId,
                    batch.getFarmerId(),
                    saved.getTotalAmount(),
                    saved.getSaleDate(),
                    "Poultry delivery batch " + batch.getBatchNumber() + " serial " + serial,
                    saved.getId());
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<SaleLotResponse> list(Long batchId, Long farmerId, Long dealerId,
                                              BuyerType buyerType, SaleLotStatus status,
                                              int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getFarmerId() != null) {
            farmerId = user.getFarmerId();
        }
        if (isDealerScoped(user, organizationId)) {
            dealerId = user.getDealerId();
        }
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "saleDate,desc,id,desc");
        Page<SaleLot> result = saleLotRepository.searchByOrganization(
                organizationId, batchId, farmerId, dealerId, buyerType, status, pageable);
        return PageResponse.of(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public SaleLotResponse get(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        SaleLot lot = saleLotRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale lot not found"));
        tenantAccessService.assertFarmerAccess(lot.getFarmerId(), lot.getDealerId());
        return toResponse(lot);
    }

    /**
     * Reverses a recorded farmer poultry sale in one transaction: the original
     * lot stays in history (marked REVERSED with reason / acting user /
     * timestamp), a new compensating reversal lot is created and linked via
     * reversal_of_id, the batch's current quantity is restored and - for a
     * dealer delivery - the farmer's ledger is debited so outstanding returns
     * to its prior value. A lot sold to a broker must first have its broker
     * sale reversed. A lot can be reversed at most once.
     */
    @Transactional
    public SaleLotResponse reverse(Long id, String reason) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        SaleLot original = saleLotRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale lot not found"));
        tenantAccessService.assertFarmerAccess(original.getFarmerId(), original.getDealerId());
        if (original.getStatus() != SaleLotStatus.AVAILABLE
                && original.getStatus() != SaleLotStatus.EXTERNAL) {
            throw new BusinessException("Only an unsold sale lot can be reversed");
        }
        if (original.getReversalOfId() != null) {
            throw new BusinessException("A reversal sale lot cannot be reversed");
        }
        if (reversalRepository.existsByDocumentTypeAndOriginalDocumentId(
                ReversalDocumentType.SALE_LOT, original.getId())) {
            throw new BusinessException("Sale lot is already reversed");
        }

        FarmerBatch batch = batchRepository.findByOrganizationIdAndIdForUpdate(
                        organizationId, original.getBatchId())
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));

        SaleLot reversal = new SaleLot();
        reversal.setOrganizationId(organizationId);
        reversal.setBatchId(original.getBatchId());
        reversal.setFarmerId(original.getFarmerId());
        reversal.setDealerId(original.getDealerId());
        reversal.setSerialNumber("REV-" + original.getSerialNumber());
        reversal.setPieces(original.getPieces());
        reversal.setWeight(original.getWeight());
        reversal.setUnitPrice(original.getUnitPrice());
        reversal.setTotalAmount(original.getTotalAmount());
        reversal.setSaleDate(LocalDate.now());
        reversal.setBuyerType(original.getBuyerType());
        reversal.setBuyerName(original.getBuyerName());
        reversal.setBuyerPhone(original.getBuyerPhone());
        reversal.setStatus(SaleLotStatus.REVERSED);
        reversal.setReversalOfId(original.getId());
        reversal.setReversalReason(reason);
        reversal.setReversedAt(Instant.now());
        reversal.setReversedBy(SecurityUtils.currentUsername());
        reversal.setNotes("Reversal of serial " + original.getSerialNumber());
        SaleLot savedReversal = saleLotRepository.save(reversal);

        batch.setCurrentQuantity(batch.getCurrentQuantity().add(original.getPieces()));

        if (original.getBuyerType() == BuyerType.DEALER) {
            ledgerService.recordSaleLotReversalDebit(
                    organizationId,
                    original.getFarmerId(),
                    original.getTotalAmount(),
                    LocalDate.now(),
                    "Reversal of sale lot serial " + original.getSerialNumber(),
                    savedReversal.getId());
        }

        original.setStatus(SaleLotStatus.REVERSED);
        original.setReversedAt(Instant.now());
        original.setReversedBy(SecurityUtils.currentUsername());
        original.setReversalReason(reason);

        TransactionReversal reversalRecord = new TransactionReversal();
        reversalRecord.setOrganizationId(organizationId);
        reversalRecord.setDocumentType(ReversalDocumentType.SALE_LOT);
        reversalRecord.setOriginalDocumentId(original.getId());
        reversalRecord.setReversalDocumentId(savedReversal.getId());
        reversalRecord.setReason(reason);
        reversalRecord.setCreatedBy(SecurityUtils.currentUsername());
        reversalRecord.setCreatedAt(Instant.now());
        reversalRepository.save(reversalRecord);

        return toResponse(savedReversal);
    }

    private SaleLotResponse toResponse(SaleLot lot) {
        Long organizationId = lot.getOrganizationId();
        String batchNumber = batchRepository.findByOrganizationIdAndId(organizationId, lot.getBatchId())
                .map(FarmerBatch::getBatchNumber).orElse(null);
        String farmerName = farmerRepository.findByOrganizationIdAndId(organizationId, lot.getFarmerId())
                .map(Farmer::getName).orElse(null);
        String dealerName = dealerRepository.findByOrganizationIdAndId(organizationId, lot.getDealerId())
                .map(Dealer::getName).orElse(null);

        Long brokerSaleId = null;
        Long brokerId = null;
        String brokerName = null;
        BigDecimal sellingPrice = null;
        BigDecimal sellingAmount = null;
        if (lot.getStatus() == SaleLotStatus.SOLD) {
            BrokerSale sale = brokerSaleRepository
                    .findFirstByOrganizationIdAndSaleLotIdAndReversalOfIdIsNullAndReversedAtIsNull(
                            organizationId, lot.getId())
                    .orElse(null);
            if (sale != null) {
                brokerSaleId = sale.getId();
                brokerId = sale.getBrokerId();
                sellingPrice = sale.getSellingPrice();
                sellingAmount = sale.getAmount();
                brokerName = brokerRepository.findByOrganizationIdAndId(organizationId, sale.getBrokerId())
                        .map(Broker::getName).orElse(null);
            }
        }
        return mapper.toResponse(lot, batchNumber, farmerName, dealerName,
                brokerSaleId, brokerId, brokerName, sellingPrice, sellingAmount);
    }

    private String resolveSerial(Long organizationId, Long batchId, String requested) {
        if (requested == null || requested.isBlank()) {
            long next = saleLotRepository.countByOrganizationIdAndBatchId(organizationId, batchId) + 1;
            return String.valueOf(next);
        }
        String serial = requested.trim();
        if (saleLotRepository.existsByOrganizationIdAndBatchIdAndSerialNumber(organizationId, batchId, serial)) {
            throw new BusinessException("Duplicate serial number for this batch");
        }
        return serial;
    }

    private void validateQuantities(SaleLotCreateRequest request) {
        if (request.pieces().signum() <= 0) {
            throw new BusinessException("Pieces must be greater than zero");
        }
        if (request.weight().signum() <= 0) {
            throw new BusinessException("Weight must be greater than zero");
        }
        if (request.unitPrice().signum() < 0) {
            throw new BusinessException("Unit price must be zero or positive");
        }
    }

    private void validateAvailability(FarmerBatch batch, BigDecimal pieces) {
        if (pieces.compareTo(batch.getCurrentQuantity()) > 0) {
            throw new BusinessException("Cannot sell more birds than batch availability ("
                    + batch.getCurrentQuantity() + ")");
        }
    }

    private void validateExternalBuyer(SaleLotCreateRequest request) {
        if (request.buyerName() == null || request.buyerName().isBlank()) {
            throw new BusinessException("Buyer name is required for an external sale");
        }
        if (request.buyerPhone() == null || request.buyerPhone().isBlank()) {
            throw new BusinessException("Buyer phone is required for an external sale");
        }
    }

    private void assertRecordable(FarmerBatch batch) {
        if (batch.getStatus() == BatchStatus.CLOSED || batch.getStatus() == BatchStatus.CANCELLED) {
            throw new BusinessException("Poultry cannot be sold from a "
                    + batch.getStatus().name().toLowerCase() + " batch");
        }
    }

    private boolean isDealerScoped(UserPrincipal user, Long organizationId) {
        if (user.getDealerId() == null) {
            return false;
        }
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.POULTRY_COMPANY)
                .orElse(false);
    }
}
