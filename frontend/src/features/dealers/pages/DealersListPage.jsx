import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { usePagination } from '../../../hooks/usePagination';
import { useDebounce } from '../../../hooks/useDebounce';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { Pagination } from '../../../components/common/Pagination';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import {
  Building2,
  Plus,
  Search,
  Eye,
  Edit2,
  Trash2,
  Shield,
  Phone,
  CreditCard,
  Store,
  RefreshCw,
  AlertTriangle,
} from 'lucide-react';

export function DealersListPage() {
  const queryClient = useQueryClient();
  const { isOrgAdmin, isManager, isDealer } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer;

  const [searchInput, setSearchInput] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const debouncedSearch = useDebounce(searchInput, 400);

  const { page, size, setPage, setSize } = usePagination(0, 10);
  const [deactivatingDealer, setDeactivatingDealer] = useState(null);

  // Fetch paginated dealers
  const {
    data: pageData,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useQuery({
    queryKey: ['dealers-list', debouncedSearch, statusFilter, page, size],
    queryFn: () =>
      dealerService.list({
        search: debouncedSearch,
        status: statusFilter,
        page,
        size,
        sort: 'id,desc',
      }),
  });

  // Deactivate mutation
  const deactivateMutation = useMutation({
    mutationFn: (id) => dealerService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['dealers-list'] });
      setDeactivatingDealer(null);
    },
  });

  const dealers = pageData?.content || [];
  const totalElements = pageData?.totalElements || 0;
  const totalPages = pageData?.totalPages || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <span className="text-xs uppercase font-bold tracking-wider text-brand-600 bg-brand-50 px-2.5 py-0.5 rounded-full border border-brand-200">
              Distribution Network
            </span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight mt-1">
            Registered Dealers
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            Feed supply dealers, enterprise shop profiles, credit limits, and assigned farmer networks
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <Button
            variant="outline"
            size="md"
            onClick={() => refetch()}
            leftIcon={RefreshCw}
            disabled={isFetching}
          >
            {isFetching ? 'Refreshing...' : 'Refresh'}
          </Button>

          {canManage && (
            <Link to="/dealers/new">
              <Button variant="primary" size="md" leftIcon={Plus} className="shadow-sm font-semibold">
                Register Dealer
              </Button>
            </Link>
          )}
        </div>
      </div>

      {/* Filter and Search Bar */}
      <Card>
        <CardContent className="p-4 sm:p-5">
          <div className="flex flex-col sm:flex-row gap-3 items-center justify-between">
            <div className="w-full sm:w-80">
              <Input
                placeholder="Search by dealer name, shop, or NID..."
                leftIcon={Search}
                value={searchInput}
                onChange={(e) => {
                  setSearchInput(e.target.value);
                  setPage(0);
                }}
              />
            </div>

            <div className="flex items-center gap-3 w-full sm:w-auto">
              <Select
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value);
                  setPage(0);
                }}
                className="w-full sm:w-44"
              >
                <option value="ALL">All Statuses</option>
                <option value="ACTIVE">ACTIVE Only</option>
                <option value="INACTIVE">INACTIVE Only</option>
              </Select>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Dealers Data Table */}
      <Card>
        <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
          <CardTitle className="text-base flex items-center gap-2">
            <Building2 className="h-4 w-4 text-brand-600" />
            Dealers Directory ({totalElements})
          </CardTitle>
        </CardHeader>

        {isLoading ? (
          <LoadingState message="Loading dealers directory from backend..." />
        ) : isError ? (
          <ErrorState
            title="Failed to Load Dealers"
            message={error?.message || 'Could not fetch dealers from server.'}
            onRetry={refetch}
          />
        ) : dealers.length === 0 ? (
          <EmptyState
            icon={Building2}
            title="No Dealers Found"
            description={
              searchInput || statusFilter !== 'ALL'
                ? 'No dealers match your search criteria. Try clearing filters.'
                : 'No dealers have been registered in this organization yet.'
            }
            actionLabel={canManage ? 'Register First Dealer' : undefined}
            onAction={canManage ? () => (window.location.href = '/dealers/new') : undefined}
          />
        ) : (
          <>
            <div className="overflow-x-auto">
              <Table>
                <Thead>
                  <Tr>
                    <Th>Dealer / Shop</Th>
                    <Th>Contact</Th>
                    <Th>NID</Th>
                    <Th>Credit Limit</Th>
                    <Th>Status</Th>
                    <Th className="text-right">Actions</Th>
                  </Tr>
                </Thead>
                <Tbody>
                  {dealers.map((dealer) => (
                    <Tr key={dealer.id}>
                      {/* Name & Shop */}
                      <Td>
                        <div className="font-bold text-slate-900">{dealer.name}</div>
                        {dealer.shopName && (
                          <div className="text-xs text-slate-500 flex items-center gap-1 mt-0.5">
                            <Store className="h-3 w-3 text-slate-400" />
                            {dealer.shopName}
                          </div>
                        )}
                        {dealer.address && (
                          <div className="text-[11px] text-slate-400 mt-0.5 truncate max-w-xs">
                            {dealer.address}
                          </div>
                        )}
                      </Td>

                      {/* Contact */}
                      <Td>
                        {dealer.phone ? (
                          <div className="flex items-center gap-1.5 text-xs text-slate-700 font-medium">
                            <Phone className="h-3.5 w-3.5 text-slate-400" />
                            {dealer.phone}
                          </div>
                        ) : (
                          <span className="text-slate-400 text-xs">—</span>
                        )}
                      </Td>

                      {/* NID */}
                      <Td>
                        {dealer.nid ? (
                          <span className="font-mono text-xs text-slate-700 bg-slate-100 px-2 py-0.5 rounded">
                            {dealer.nid}
                          </span>
                        ) : (
                          <span className="text-slate-400 text-xs">—</span>
                        )}
                      </Td>

                      {/* Credit Limit */}
                      <Td>
                        <div className="font-mono font-semibold text-slate-900 text-xs flex items-center gap-1">
                          <CreditCard className="h-3.5 w-3.5 text-emerald-600" />
                          ৳{Number(dealer.creditLimit || 0).toLocaleString(undefined, {
                            minimumFractionDigits: 2,
                            maximumFractionDigits: 2,
                          })}
                        </div>
                      </Td>

                      {/* Status */}
                      <Td>
                        <Badge
                          variant={dealer.status === 'ACTIVE' ? 'success' : 'danger'}
                          size="sm"
                        >
                          {dealer.status}
                        </Badge>
                      </Td>

                      {/* Actions */}
                      <Td className="text-right">
                        <div className="flex items-center justify-end gap-1.5">
                          <Link to={`/dealers/${dealer.id}`}>
                            <Button
                              variant="ghost"
                              size="sm"
                              title="View dealer details"
                              className="h-8 w-8 p-0"
                            >
                              <Eye className="h-4 w-4 text-slate-600" />
                            </Button>
                          </Link>

                          {canManage && (
                            <>
                              <Link to={`/dealers/${dealer.id}/edit`}>
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  title="Edit dealer profile"
                                  className="h-8 w-8 p-0"
                                >
                                  <Edit2 className="h-4 w-4 text-brand-600" />
                                </Button>
                              </Link>

                              {dealer.status === 'ACTIVE' && (
                                <Button
                                  variant="ghost"
                                  size="sm"
                                  title="Deactivate dealer"
                                  onClick={() => setDeactivatingDealer(dealer)}
                                  className="h-8 w-8 p-0 hover:text-red-600"
                                >
                                  <Trash2 className="h-4 w-4 text-slate-400 hover:text-red-600" />
                                </Button>
                              )}
                            </>
                          )}
                        </div>
                      </Td>
                    </Tr>
                  ))}
                </Tbody>
              </Table>
            </div>

            {/* Pagination Controls */}
            <div className="p-4 border-t border-slate-100">
              <Pagination
                page={page}
                totalPages={totalPages}
                totalElements={totalElements}
                size={size}
                onPageChange={setPage}
                onSizeChange={setSize}
              />
            </div>
          </>
        )}
      </Card>

      {/* Deactivate Confirmation Modal */}
      <Modal
        isOpen={!!deactivatingDealer}
        onClose={() => setDeactivatingDealer(null)}
        title="Deactivate Dealer"
        description="Are you sure you want to deactivate this dealer? Their profile will be marked as INACTIVE."
        maxWidth="max-w-md"
      >
        {deactivatingDealer && (
          <div className="space-y-4">
            <div className="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 text-xs flex items-start gap-2.5">
              <AlertTriangle className="h-4 w-4 text-amber-600 shrink-0 mt-0.5" />
              <div>
                <strong>{deactivatingDealer.name}</strong> ({deactivatingDealer.shopName || 'No shop'})
                will be set to INACTIVE. Assigned farmers will remain in the system.
              </div>
            </div>

            <ModalFooter>
              <Button
                variant="outline"
                size="md"
                onClick={() => setDeactivatingDealer(null)}
                disabled={deactivateMutation.isPending}
              >
                Cancel
              </Button>
              <Button
                variant="danger"
                size="md"
                onClick={() => deactivateMutation.mutate(deactivatingDealer.id)}
                isLoading={deactivateMutation.isPending}
              >
                Confirm Deactivation
              </Button>
            </ModalFooter>
          </div>
        )}
      </Modal>
    </div>
  );
}

export default DealersListPage;
