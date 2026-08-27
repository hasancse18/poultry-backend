import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { batchService } from '../../../services/batchService';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Select } from '../../../components/common/Select';
import { Card, CardContent } from '../../../components/common/Card';
import { Pagination } from '../../../components/common/Pagination';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import { formatDate } from '../../../utils/formatters';
import {
  Layers,
  Plus,
  Eye,
  Users,
  Store,
  Calendar,
  Activity,
  Wheat,
  Scale,
  TrendingDown,
} from 'lucide-react';

const STATUS_CONFIG = {
  ACTIVE: { variant: 'success', label: 'ACTIVE' },
  SOLD: { variant: 'primary', label: 'SOLD' },
  CLOSED: { variant: 'default', label: 'CLOSED' },
  CANCELLED: { variant: 'danger', label: 'CANCELLED' },
};

export function BatchesListPage() {
  const navigate = useNavigate();
  const { isOrgAdmin, isManager, isDealer, isFarmer } = useAuth();
  const canCreate = isOrgAdmin || isManager || isDealer || isFarmer;

  const [selectedStatus, setSelectedStatus] = useState('');
  const [selectedFarmer, setSelectedFarmer] = useState('');
  const [selectedDealer, setSelectedDealer] = useState('');
  const [page, setPage] = useState(0);
  const pageSize = 15;

  // Fetch Farmers for filter & lookup
  const { data: farmersData } = useQuery({
    queryKey: ['farmers-all-lookup'],
    queryFn: () => farmerService.list({ size: 200 }),
    staleTime: 5 * 60 * 1000,
  });
  const farmers = farmersData?.content || [];

  // Fetch Dealers for filter & lookup
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-all-lookup'],
    queryFn: () => dealerService.list({ size: 100 }),
    staleTime: 5 * 60 * 1000,
  });
  const dealers = dealersData?.content || [];

  // Fetch Batches
  const {
    data: batchesData,
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: [
      'batches-list',
      {
        dealerId: selectedDealer || undefined,
        farmerId: selectedFarmer || undefined,
        status: selectedStatus || undefined,
        page,
        size: pageSize,
      },
    ],
    queryFn: () =>
      batchService.list({
        dealerId: selectedDealer || undefined,
        farmerId: selectedFarmer || undefined,
        status: selectedStatus || undefined,
        page,
        size: pageSize,
      }),
  });

  const batches = batchesData?.content || [];
  const totalElements = batchesData?.totalElements || 0;
  const totalPages = batchesData?.totalPages || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-black text-slate-900 tracking-tight">Flock Batches</h1>
            <Badge variant="primary" size="md">
              {totalElements} {totalElements === 1 ? 'batch' : 'batches'}
            </Badge>
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Track flock placement, daily mortality, feed consumption, and growth progression across farms
          </p>
        </div>

        {canCreate && (
          <Link to="/batches/new">
            <Button variant="primary" size="md" leftIcon={Plus} className="shadow-sm font-semibold">
              Start New Batch
            </Button>
          </Link>
        )}
      </div>

      {/* Filter Bar */}
      <Card className="border-slate-200/80 shadow-subtle">
        <CardContent className="p-4">
          <div className="grid grid-cols-1 sm:grid-cols-12 gap-3">
            {/* Status Filter */}
            <div className="sm:col-span-4">
              <Select
                value={selectedStatus}
                onChange={(e) => {
                  setSelectedStatus(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Statuses</option>
                <option value="ACTIVE">Active (Growing Flock)</option>
                <option value="SOLD">Sold (Harvested / Delivered)</option>
                <option value="CLOSED">Closed (Completed Settlement)</option>
                <option value="CANCELLED">Cancelled</option>
              </Select>
            </div>

            {/* Farmer Filter */}
            <div className="sm:col-span-4">
              <Select
                value={selectedFarmer}
                onChange={(e) => {
                  setSelectedFarmer(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Farmers</option>
                {farmers.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name} ({f.code || f.phone})
                  </option>
                ))}
              </Select>
            </div>

            {/* Dealer Filter */}
            <div className="sm:col-span-4">
              <Select
                value={selectedDealer}
                onChange={(e) => {
                  setSelectedDealer(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Dealers</option>
                {dealers.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.shopName || d.code})
                  </option>
                ))}
              </Select>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Table Data View */}
      {isLoading ? (
        <LoadingState message="Loading flock batches..." />
      ) : isError ? (
        <ErrorState
          title="Failed to load batches"
          message={error?.message || 'Could not communicate with the backend.'}
          onRetry={refetch}
        />
      ) : batches.length === 0 ? (
        <EmptyState
          icon={Layers}
          title="No batches found"
          message={
            selectedStatus || selectedFarmer || selectedDealer
              ? 'No flock batches match the selected filters.'
              : 'No flock batches have been started yet.'
          }
          action={
            canCreate && !selectedStatus && !selectedFarmer && !selectedDealer ? (
              <Button variant="primary" size="md" leftIcon={Plus} onClick={() => navigate('/batches/new')}>
                Start First Batch
              </Button>
            ) : null
          }
        />
      ) : (
        <Card className="overflow-hidden border-slate-200/80 shadow-subtle">
          <div className="overflow-x-auto">
            <Table>
              <Thead>
                <Tr>
                  <Th>Batch # / Date</Th>
                  <Th>Farmer</Th>
                  <Th>Age (Days)</Th>
                  <Th className="text-right">Initial Birds</Th>
                  <Th className="text-right">Live Birds</Th>
                  <Th className="text-right">Mortality %</Th>
                  <Th className="text-right">Total Feed</Th>
                  <Th className="text-right">Avg Weight</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Action</Th>
                </Tr>
              </Thead>
              <Tbody>
                {batches.map((b) => {
                  const statusConf = STATUS_CONFIG[b.status] || { variant: 'default', label: b.status };
                  const initialQty = Number(b.initialQuantity) || 0;
                  const currentQty = Number(b.currentQuantity) || 0;
                  const mortRate = b.mortalityRate ? Number(b.mortalityRate).toFixed(2) : '0.00';
                  const feedConsumed = Number(b.totalFeedConsumed) || 0;
                  const avgWeight = b.latestAverageWeight ? `${Number(b.latestAverageWeight).toFixed(3)} kg` : '—';

                  return (
                    <Tr key={b.id} className="hover:bg-slate-50/70 transition-colors">
                      {/* Batch # */}
                      <Td>
                        <Link
                          to={`/batches/${b.id}`}
                          className="font-bold text-slate-900 hover:text-brand-700 font-mono transition-colors block"
                        >
                          {b.batchNumber}
                        </Link>
                        <span className="text-[11px] text-slate-400 font-medium">
                          Placed: {formatDate(b.placementDate)}
                        </span>
                      </Td>

                      {/* Farmer */}
                      <Td>
                        <div className="font-semibold text-slate-900">
                          <Link to={`/farmers/${b.farmerId}`} className="hover:underline">
                            {b.farmerName || `Farmer #${b.farmerId}`}
                          </Link>
                        </div>
                        <div className="text-[11px] text-slate-500 font-mono">
                          {b.dealerName || '—'}
                        </div>
                      </Td>

                      {/* Age in Days */}
                      <Td>
                        <span className="font-mono text-xs font-bold text-indigo-700 bg-indigo-50 px-2 py-0.5 rounded-md border border-indigo-100">
                          {b.batchAgeDays} {b.batchAgeDays === 1 ? 'day' : 'days'}
                        </span>
                      </Td>

                      {/* Initial Birds */}
                      <Td className="text-right font-mono text-xs text-slate-600">
                        {initialQty.toLocaleString()}
                      </Td>

                      {/* Current Live Birds */}
                      <Td className="text-right font-mono text-sm font-black text-slate-900">
                        {currentQty.toLocaleString()}
                      </Td>

                      {/* Mortality Rate */}
                      <Td className="text-right">
                        <span
                          className={`font-mono text-xs font-bold ${
                            Number(mortRate) > 5 ? 'text-rose-700' : 'text-slate-700'
                          }`}
                        >
                          {mortRate}%
                        </span>
                      </Td>

                      {/* Total Feed */}
                      <Td className="text-right font-mono text-xs text-slate-800">
                        {feedConsumed > 0 ? `${feedConsumed.toLocaleString()} kg` : '—'}
                      </Td>

                      {/* Avg Weight */}
                      <Td className="text-right font-mono text-xs text-slate-800">
                        {avgWeight}
                      </Td>

                      {/* Status */}
                      <Td>
                        <Badge variant={statusConf.variant} size="sm">
                          {statusConf.label}
                        </Badge>
                      </Td>

                      {/* Action */}
                      <Td className="text-right">
                        <Link to={`/batches/${b.id}`}>
                          <Button
                            variant="ghost"
                            size="sm"
                            className="h-8 w-8 p-0 text-slate-600 hover:text-brand-700"
                            title="View batch dashboard"
                          >
                            <Eye className="h-4 w-4" />
                          </Button>
                        </Link>
                      </Td>
                    </Tr>
                  );
                })}
              </Tbody>
            </Table>
          </div>

          {/* Pagination */}
          <div className="p-4 border-t border-slate-100">
            <Pagination
              currentPage={page}
              totalPages={totalPages}
              totalItems={totalElements}
              pageSize={pageSize}
              onPageChange={(newPage) => setPage(newPage)}
            />
          </div>
        </Card>
      )}
    </div>
  );
}

export default BatchesListPage;
