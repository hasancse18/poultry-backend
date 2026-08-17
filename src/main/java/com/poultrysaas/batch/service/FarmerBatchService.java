package com.poultrysaas.batch.service;

import com.poultrysaas.batch.dto.BatchCreateRequest;
import com.poultrysaas.batch.dto.BatchResponse;
import com.poultrysaas.batch.dto.BatchSummary;
import com.poultrysaas.batch.dto.BatchUpdateRequest;
import com.poultrysaas.batch.dto.DailyRecordRequest;
import com.poultrysaas.batch.dto.DailyRecordResponse;
import com.poultrysaas.batch.entity.BatchStatus;
import com.poultrysaas.batch.entity.DailyBatchRecord;
import com.poultrysaas.batch.entity.FarmerBatch;
import com.poultrysaas.batch.mapper.BatchMapper;
import com.poultrysaas.batch.repository.DailyBatchRecordRepository;
import com.poultrysaas.batch.repository.FarmerBatchRepository;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.common.service.SequenceService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FarmerBatchService {

    private static final String BATCH_PREFIX = "BATCH";

    private final FarmerBatchRepository batchRepository;
    private final DailyBatchRecordRepository recordRepository;
    private final FarmerRepository farmerRepository;
    private final DealerRepository dealerRepository;
    private final OrganizationRepository organizationRepository;
    private final SequenceService sequenceService;
    private final BatchMapper mapper;
    private final TenantAccessService tenantAccessService;

    public FarmerBatchService(FarmerBatchRepository batchRepository,
                              DailyBatchRecordRepository recordRepository,
                              FarmerRepository farmerRepository,
                              DealerRepository dealerRepository,
                              OrganizationRepository organizationRepository,
                              SequenceService sequenceService,
                              BatchMapper mapper,
                              TenantAccessService tenantAccessService) {
        this.batchRepository = batchRepository;
        this.recordRepository = recordRepository;
        this.farmerRepository = farmerRepository;
        this.dealerRepository = dealerRepository;
        this.organizationRepository = organizationRepository;
        this.sequenceService = sequenceService;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public BatchResponse create(BatchCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Farmer farmer = findScopedFarmer(organizationId, request.farmerId());

        FarmerBatch batch = new FarmerBatch();
        batch.setOrganizationId(organizationId);
        batch.setFarmerId(farmer.getId());
        batch.setDealerId(farmer.getDealerId());
        batch.setBatchNumber(sequenceService.nextNumber(
                organizationId, SequenceService.DOCUMENT_BATCH, BATCH_PREFIX));
        batch.setPlacementDate(request.placementDate());
        batch.setInitialQuantity(request.initialQuantity());
        batch.setCurrentQuantity(request.initialQuantity());
        batch.setStatus(BatchStatus.ACTIVE);
        batch.setNotes(request.notes());
        FarmerBatch saved = batchRepository.save(batch);
        return mapper.toResponse(saved, summarize(saved));
    }

    @Transactional(readOnly = true)
    public PageResponse<BatchResponse> list(Long dealerId, Long farmerId, BatchStatus status,
                                            int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getFarmerId() != null) {
            farmerId = user.getFarmerId();
        }
        if (isDealerScoped(user, organizationId)) {
            dealerId = user.getDealerId();
        }
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,desc");
        Page<FarmerBatch> result = batchRepository.searchByOrganization(
                organizationId, dealerId, farmerId, status, pageable);
        return PageResponse.of(result.map(batch -> mapper.toResponse(batch, summarize(batch))));
    }

    @Transactional(readOnly = true)
    public BatchResponse get(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        FarmerBatch batch = findScopedBatch(organizationId, id);
        return mapper.toResponse(batch, summarize(batch));
    }

    @Transactional
    public BatchResponse update(Long id, BatchUpdateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        FarmerBatch batch = batchRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        tenantAccessService.assertFarmerAccess(batch.getFarmerId(), batch.getDealerId());
        batch.setStatus(request.status());
        batch.setNotes(request.notes());
        return mapper.toResponse(batch, summarize(batch));
    }

    @Transactional
    public DailyRecordResponse createDailyRecord(Long batchId, DailyRecordRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        FarmerBatch batch = batchRepository.findByOrganizationIdAndIdForUpdate(organizationId, batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        tenantAccessService.assertFarmerAccess(batch.getFarmerId(), batch.getDealerId());
        assertRecordable(batch);
        if (recordRepository.existsByOrganizationIdAndBatchIdAndRecordDate(
                organizationId, batchId, request.recordDate())) {
            throw new BusinessException("A daily record already exists for this date");
        }
        DailyBatchRecord record = new DailyBatchRecord();
        record.setOrganizationId(organizationId);
        record.setBatchId(batchId);
        record.setRecordDate(request.recordDate());
        apply(record, request);
        validateMortality(batch, record.getMortality());
        batch.setCurrentQuantity(batch.getCurrentQuantity().subtract(record.getMortality()));
        recordRepository.save(record);
        return mapper.toDailyResponse(record);
    }

    @Transactional(readOnly = true)
    public PageResponse<DailyRecordResponse> listDailyRecords(Long batchId, int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        FarmerBatch batch = findScopedBatch(organizationId, batchId);
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "recordDate,desc");
        Page<DailyBatchRecord> result = recordRepository.findByOrganizationIdAndBatchId(
                organizationId, batch.getId(), pageable);
        return PageResponse.of(result.map(mapper::toDailyResponse));
    }

    @Transactional
    public DailyRecordResponse updateDailyRecord(Long batchId, Long entryId, DailyRecordRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        FarmerBatch batch = batchRepository.findByOrganizationIdAndIdForUpdate(organizationId, batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        tenantAccessService.assertFarmerAccess(batch.getFarmerId(), batch.getDealerId());
        assertRecordable(batch);
        DailyBatchRecord record = recordRepository.findByOrganizationIdAndId(organizationId, entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Daily record not found"));
        if (!record.getBatchId().equals(batchId)) {
            throw new ResourceNotFoundException("Daily record not found");
        }
        DailyBatchRecord duplicate = recordRepository.findByOrganizationIdAndBatchIdAndRecordDate(
                organizationId, batchId, request.recordDate())
                .orElse(null);
        if (duplicate != null && !duplicate.getId().equals(entryId)) {
            throw new BusinessException("A daily record already exists for this date");
        }
        BigDecimal oldMortality = record.getMortality();
        record.setRecordDate(request.recordDate());
        apply(record, request);
        BigDecimal reverted = batch.getCurrentQuantity().add(oldMortality);
        validateMortality(batch, record.getMortality());
        batch.setCurrentQuantity(reverted.subtract(record.getMortality()));
        recordRepository.save(record);
        return mapper.toDailyResponse(record);
    }

    private void apply(DailyBatchRecord record, DailyRecordRequest request) {
        record.setMortality(normalize(request.mortality()));
        record.setFeedRequired(normalize(request.feedRequired()));
        record.setFeedConsumed(normalize(request.feedConsumed()));
        record.setMedicineUsage(normalize(request.medicineUsage()));
        record.setVaccineUsage(normalize(request.vaccineUsage()));
        record.setAverageWeight(normalizeNullable(request.averageWeight()));
        record.setNotes(request.notes());
    }

    private void validateMortality(FarmerBatch batch, BigDecimal mortality) {
        if (mortality.compareTo(batch.getCurrentQuantity()) > 0) {
            throw new BusinessException("Mortality cannot exceed available birds ("
                    + batch.getCurrentQuantity() + ")");
        }
    }

    private void assertRecordable(FarmerBatch batch) {
        if (batch.getStatus() == BatchStatus.CLOSED || batch.getStatus() == BatchStatus.CANCELLED) {
            throw new BusinessException("Daily records cannot be recorded for a "
                    + batch.getStatus().name().toLowerCase() + " batch");
        }
    }

    private FarmerBatch findScopedBatch(Long organizationId, Long id) {
        FarmerBatch batch = batchRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
        tenantAccessService.assertFarmerAccess(batch.getFarmerId(), batch.getDealerId());
        return batch;
    }

    private Farmer findScopedFarmer(Long organizationId, Long farmerId) {
        Farmer farmer = farmerRepository.findByOrganizationIdAndId(organizationId, farmerId)
                .orElseThrow(() -> new BusinessException("Farmer does not exist in this organization"));
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        return farmer;
    }

    private BatchSummary summarize(FarmerBatch batch) {
        long ageDays = ChronoUnit.DAYS.between(batch.getPlacementDate(), LocalDate.now());
        BigDecimal totalMortality = batch.getInitialQuantity().subtract(batch.getCurrentQuantity());
        BigDecimal mortalityRate = totalMortality.multiply(BigDecimal.valueOf(100))
                .divide(batch.getInitialQuantity(), 2, RoundingMode.HALF_UP);

        List<Object[]> usageRows = recordRepository.usageTotals(batch.getOrganizationId(), batch.getId());
        Object[] totals = usageRows.isEmpty() ? new Object[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO}
                : usageRows.get(0);
        BigDecimal feed = toBigDecimal(totals[0]);
        BigDecimal medicine = toBigDecimal(totals[1]);
        BigDecimal vaccine = toBigDecimal(totals[2]);

        DailyBatchRecord latest = null;
        for (DailyBatchRecord record : recordRepository.findByOrganizationIdAndBatchId(
                batch.getOrganizationId(), batch.getId())) {
            if (latest == null || record.getRecordDate().isAfter(latest.getRecordDate())) {
                latest = record;
            }
        }

        String farmerName = farmerRepository.findByOrganizationIdAndId(
                        batch.getOrganizationId(), batch.getFarmerId())
                .map(Farmer::getName).orElse(null);
        String dealerName = dealerRepository.findByOrganizationIdAndId(
                        batch.getOrganizationId(), batch.getDealerId())
                .map(Dealer::getName).orElse(null);

        return new BatchSummary(
                farmerName,
                dealerName,
                ageDays,
                totalMortality,
                mortalityRate,
                feed,
                medicine,
                vaccine,
                latest == null ? null : latest.getAverageWeight(),
                latest == null ? null : latest.getRecordDate());
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return BigDecimal.valueOf(((Number) value).longValue());
    }

    private BigDecimal normalize(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal normalizeNullable(BigDecimal value) {
        return value;
    }

    /**
     * A DEALER-scoped user is limited to batches of farmers assigned to their
     * dealer only in a POULTRY_COMPANY organization; in a DEALER-type
     * organization the whole tenant is the dealer's business.
     */
    private boolean isDealerScoped(UserPrincipal user, Long organizationId) {
        if (user.getDealerId() == null) {
            return false;
        }
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.POULTRY_COMPANY)
                .orElse(false);
    }
}
