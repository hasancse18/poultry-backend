import React, { useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { batchService } from '../../../services/batchService';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Badge } from '../../../components/common/Badge';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Select } from '../../../components/common/Select';
import { Input } from '../../../components/common/Input';
import { Pagination } from '../../../components/common/Pagination';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import { DailyRecordModal } from '../components/DailyRecordModal';
import { formatDate } from '../../../utils/formatters';
import {
  Layers,
  ArrowLeft,
  Plus,
  Edit2,
  Calendar,
  Users,
  Store,
  Activity,
  Wheat,
  Scale,
  Pill,
  TrendingDown,
  Clock,
  CheckCircle,
  RefreshCw,
  FileText,
} from 'lucide-react';

const STATUS_CONFIG = {
  ACTIVE: { variant: 'success', label: 'ACTIVE' },
  SOLD: { variant: 'primary', label: 'SOLD' },
  CLOSED: { variant: 'default', label: 'CLOSED' },
  CANCELLED: { variant: 'danger', label: 'CANCELLED' },
};

export function BatchDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { isOrgAdmin, isManager, isDealer, isFarmer } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer || isFarmer;

  const [page, setPage] = useState(0);
  const pageSize = 15;

  // Daily log modal state
  const [isRecordModalOpen, setIsRecordModalOpen] = useState(false);
  const [editingRecord, setEditingRecord] = useState(null);

  // Status update modal state
  const [isStatusModalOpen, setIsStatusModalOpen] = useState(false);
  const [newStatus, setNewStatus] = useState('ACTIVE');
  const [newNotes, setNewNotes] = useState('');

  // Fetch Batch Details (includes aggregated summary from backend)
  const {
    data: batch,
    isLoading: isBatchLoading,
    isError: isBatchError,
    error: batchError,
    refetch: refetchBatch,
  } = useQuery({
    queryKey: ['batch-detail', id],
    queryFn: () => batchService.get(id),
    enabled: !!id,
  });

  // Fetch Daily Records
  const {
    data: recordsData,
    isLoading: isRecordsLoading,
    isError: isRecordsError,
    error: recordsError,
    refetch: refetchRecords,
  } = useQuery({
    queryKey: ['batch-daily-records', id, page, pageSize],
    queryFn: () => batchService.listDailyRecords(id, { page, size: pageSize }),
    enabled: !!id,
  });

  // Update Batch Status Mutation
  const updateStatusMutation = useMutation({
    mutationFn: (payload) => batchService.update(id, payload),
    onSuccess: (updated) => {
      queryClient.setQueryData(['batch-detail', id], updated);
      queryClient.invalidateQueries({ queryKey: ['batches-list'] });
      setIsStatusModalOpen(false);
    },
  });

  const handleOpenStatusModal = () => {
    if (batch) {
      setNewStatus(batch.status);
      setNewNotes(batch.notes || '');
      setIsStatusModalOpen(true);
    }
  };

  const handleSaveStatus = (e) => {
    e.preventDefault();
    updateStatusMutation.mutate({
      status: newStatus,
      notes: newNotes,
    });
  };

  const handleOpenNewRecord = () => {
    setEditingRecord(null);
    setIsRecordModalOpen(true);
  };

  const handleOpenEditRecord = (record) => {
    setEditingRecord(record);
    setIsRecordModalOpen(true);
  };

  const handleRefresh = () => {
    refetchBatch();
    refetchRecords();
  };

  if (isBatchLoading) {
    return <LoadingState message="Loading flock batch overview..." />;
  }

  if (isBatchError) {
    return (
      <ErrorState
        title="Failed to load batch"
        message={batchError?.message || 'Flock batch not found or inaccessible.'}
        onRetry={refetchBatch}
      />
    );
  }

  const statusConf = STATUS_CONFIG[batch.status] || { variant: 'default', label: batch.status };
  const records = recordsData?.content || [];
  const totalElements = recordsData?.totalElements || 0;
  const totalPages = recordsData?.totalPages || 0;

  const initialQty = Number(batch.initialQuantity) || 0;
  const currentQty = Number(batch.currentQuantity) || 0;
  const totalMortality = Number(batch.totalMortality) || 0;
  const survivalRate = initialQty > 0 ? ((currentQty / initialQty) * 100).toFixed(1) : '100';
  const mortRate = batch.mortalityRate ? Number(batch.mortalityRate).toFixed(2) : '0.00';
  const feedConsumed = Number(batch.totalFeedConsumed) || 0;
  const avgWeight = batch.latestAverageWeight ? `${Number(batch.latestAverageWeight).toFixed(3)} kg` : '—';

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/batches">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Batches">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2.5">
              <h1 className="text-2xl font-black text-slate-900 tracking-tight font-mono">
                {batch.batchNumber}
              </h1>
              <Badge variant={statusConf.variant} size="md">
                {statusConf.label}
              </Badge>
            </div>
            <p className="text-xs text-slate-500 mt-0.5">
              Placed on {formatDate(batch.placementDate)} · Farmer: <strong>{batch.farmerName}</strong> · Dealer: <strong>{batch.dealerName}</strong>
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <Button
            variant="outline"
            size="md"
            leftIcon={RefreshCw}
            onClick={handleRefresh}
            className="text-xs font-semibold text-slate-700 shadow-sm"
          >
            Refresh
          </Button>

          {canManage && (
            <>
              <Button
                variant="outline"
                size="md"
                leftIcon={Edit2}
                onClick={handleOpenStatusModal}
                className="font-semibold text-slate-700"
              >
                Update Status
              </Button>

              <Button
                variant="primary"
                size="md"
                leftIcon={Plus}
                onClick={handleOpenNewRecord}
                className="shadow-sm font-semibold"
              >
                Record Daily Farm Log
              </Button>
            </>
          )}
        </div>
      </div>

      {/* Operational KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Live Population & Survival */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Flock Live Population
            </span>
            <div className="p-2 rounded-lg bg-emerald-50 text-emerald-700">
              <Activity className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-3xl font-black font-mono text-slate-900">
              {currentQty.toLocaleString()}
            </span>
            <span className="text-xs text-slate-500">/ {initialQty.toLocaleString()} placed</span>
          </div>
          <div className="mt-2.5 w-full bg-slate-100 rounded-full h-1.5 overflow-hidden">
            <div
              className="bg-emerald-600 h-1.5 rounded-full"
              style={{ width: `${Math.min(100, Number(survivalRate))}%` }}
            />
          </div>
          <span className="text-[11px] text-emerald-700 font-semibold block mt-1">
            {survivalRate}% Survival Rate
          </span>
        </Card>

        {/* Batch Age */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Flock Age
            </span>
            <div className="p-2 rounded-lg bg-indigo-50 text-indigo-700">
              <Clock className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-3xl font-black font-mono text-indigo-900">
              {batch.batchAgeDays}
            </span>
            <span className="text-sm font-semibold text-slate-500">
              {batch.batchAgeDays === 1 ? 'day old' : 'days old'}
            </span>
          </div>
          <span className="text-[11px] text-slate-400 block mt-2">
            Placed: {formatDate(batch.placementDate)}
          </span>
        </Card>

        {/* Mortality */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Total Mortality
            </span>
            <div className="p-2 rounded-lg bg-rose-50 text-rose-700">
              <TrendingDown className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-3xl font-black font-mono text-rose-700">
              {totalMortality.toLocaleString()}
            </span>
            <span className="text-xs text-rose-600 font-semibold">({mortRate}%)</span>
          </div>
          <span className="text-[11px] text-slate-400 block mt-2">
            cumulative bird losses
          </span>
        </Card>

        {/* Feed Consumed */}
        <Card className="border-slate-200/80 shadow-subtle p-5">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
              Total Feed Intake
            </span>
            <div className="p-2 rounded-lg bg-amber-50 text-amber-700">
              <Wheat className="h-4 w-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-3xl font-black font-mono text-slate-900">
              {feedConsumed.toLocaleString()}
            </span>
            <span className="text-xs text-slate-500">kg feed</span>
          </div>
          <span className="text-[11px] text-slate-400 block mt-2">
            Latest Avg Weight: <strong>{avgWeight}</strong>
          </span>
        </Card>
      </div>

      {/* Daily Records Log Table */}
      <Card className="overflow-hidden border-slate-200/80 shadow-subtle">
        <CardHeader className="p-4 border-b border-slate-100 flex flex-row items-center justify-between">
          <CardTitle className="text-sm flex items-center gap-2">
            <Calendar className="h-4 w-4 text-brand-600" />
            Daily Farm Logs &amp; Feed Records ({totalElements})
          </CardTitle>

          {canManage && (
            <Button
              variant="outline"
              size="sm"
              leftIcon={Plus}
              onClick={handleOpenNewRecord}
              className="text-xs font-semibold"
            >
              Add Entry
            </Button>
          )}
        </CardHeader>

        {isRecordsLoading ? (
          <LoadingState message="Loading daily farm log records..." />
        ) : isRecordsError ? (
          <ErrorState
            title="Failed to load daily records"
            message={recordsError?.message || 'Could not fetch records.'}
            onRetry={refetchRecords}
          />
        ) : records.length === 0 ? (
          <EmptyState
            icon={Calendar}
            title="No daily records logged yet"
            message="Start recording daily mortality, feed intake, and bird weights to monitor flock growth."
            action={
              canManage ? (
                <Button variant="primary" size="md" leftIcon={Plus} onClick={handleOpenNewRecord}>
                  Log First Day Entry
                </Button>
              ) : null
            }
          />
        ) : (
          <div className="overflow-x-auto">
            <Table>
              <Thead>
                <Tr>
                  <Th>Log Date</Th>
                  <Th className="text-right">Mortality</Th>
                  <Th className="text-right">Feed Consumed</Th>
                  <Th className="text-right">Feed Target</Th>
                  <Th className="text-right">Avg Weight</Th>
                  <Th className="text-right">Medication</Th>
                  <Th className="text-right">Vaccine</Th>
                  <Th>Notes</Th>
                  {canManage && <Th className="text-right">Action</Th>}
                </Tr>
              </Thead>
              <Tbody>
                {records.map((r) => {
                  const mort = Number(r.mortality) || 0;
                  const feedC = Number(r.feedConsumed) || 0;
                  const feedR = Number(r.feedRequired) || 0;
                  const weight = r.averageWeight ? `${Number(r.averageWeight).toFixed(3)} kg` : '—';
                  const med = Number(r.medicineUsage) || 0;
                  const vac = Number(r.vaccineUsage) || 0;

                  return (
                    <Tr key={r.id} className="hover:bg-slate-50/70 text-xs">
                      {/* Date */}
                      <Td className="whitespace-nowrap font-mono text-[11px] font-semibold text-slate-900">
                        {formatDate(r.recordDate)}
                      </Td>

                      {/* Mortality */}
                      <Td className="text-right font-mono font-bold">
                        <span className={mort > 0 ? 'text-rose-700' : 'text-slate-400'}>
                          {mort > 0 ? `-${mort}` : '0'}
                        </span>
                      </Td>

                      {/* Feed Consumed */}
                      <Td className="text-right font-mono font-semibold text-slate-800">
                        {feedC > 0 ? `${feedC} kg` : '—'}
                      </Td>

                      {/* Feed Target */}
                      <Td className="text-right font-mono text-slate-500">
                        {feedR > 0 ? `${feedR} kg` : '—'}
                      </Td>

                      {/* Avg Weight */}
                      <Td className="text-right font-mono font-bold text-indigo-700">
                        {weight}
                      </Td>

                      {/* Med */}
                      <Td className="text-right font-mono text-slate-700">
                        {med > 0 ? `${med} u` : '—'}
                      </Td>

                      {/* Vaccine */}
                      <Td className="text-right font-mono text-slate-700">
                        {vac > 0 ? `${vac} d` : '—'}
                      </Td>

                      {/* Notes */}
                      <Td className="text-slate-500 max-w-xs truncate">
                        {r.notes || '—'}
                      </Td>

                      {/* Actions */}
                      {canManage && (
                        <Td className="text-right">
                          <Button
                            variant="ghost"
                            size="sm"
                            className="h-7 w-7 p-0 text-slate-400 hover:text-brand-700"
                            onClick={() => handleOpenEditRecord(r)}
                            title="Edit log entry"
                          >
                            <Edit2 className="h-3.5 w-3.5" />
                          </Button>
                        </Td>
                      )}
                    </Tr>
                  );
                })}
              </Tbody>
            </Table>
          </div>
        )}

        {/* Pagination */}
        {records.length > 0 && (
          <div className="p-4 border-t border-slate-100">
            <Pagination
              currentPage={page}
              totalPages={totalPages}
              totalItems={totalElements}
              pageSize={pageSize}
              onPageChange={(newPage) => setPage(newPage)}
            />
          </div>
        )}
      </Card>

      {/* Daily Record Create/Edit Modal */}
      <DailyRecordModal
        isOpen={isRecordModalOpen}
        onClose={() => setIsRecordModalOpen(false)}
        batchId={batch.id}
        initialData={editingRecord}
        currentLiveBirds={currentQty}
      />

      {/* Update Batch Status Modal */}
      <Modal
        isOpen={isStatusModalOpen}
        onClose={() => setIsStatusModalOpen(false)}
        title="Update Batch Status"
        description="Transition the lifecycle state of this flock batch."
      >
        <form onSubmit={handleSaveStatus} className="space-y-4">
          <div>
            <Select
              label="Batch Lifecycle Status"
              value={newStatus}
              onChange={(e) => setNewStatus(e.target.value)}
              required
            >
              <option value="ACTIVE">ACTIVE (Flock Growing / Daily Records Open)</option>
              <option value="SOLD">SOLD (Harvested / Delivered to Sales)</option>
              <option value="CLOSED">CLOSED (Completed Settlement)</option>
              <option value="CANCELLED">CANCELLED (Terminated Early)</option>
            </Select>
          </div>

          <div>
            <Input
              label="Batch Notes"
              value={newNotes}
              onChange={(e) => setNewNotes(e.target.value)}
              placeholder="e.g. Birds harvested and delivered to wholesale broker"
            />
          </div>

          <ModalFooter>
            <Button
              type="button"
              variant="outline"
              size="md"
              onClick={() => setIsStatusModalOpen(false)}
              disabled={updateStatusMutation.isPending}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="primary"
              size="md"
              leftIcon={CheckCircle}
              isLoading={updateStatusMutation.isPending}
            >
              Save Status
            </Button>
          </ModalFooter>
        </form>
      </Modal>
    </div>
  );
}

export default BatchDetailsPage;
