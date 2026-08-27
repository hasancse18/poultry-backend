import React, { useState, useMemo } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { farmerService } from '../../../services/farmerService';
import { dealerService } from '../../../services/dealerService';
import { useAuth } from '../../auth/hooks/useAuth';
import { useDebounce } from '../../../hooks/useDebounce';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Select } from '../../../components/common/Select';
import { Badge } from '../../../components/common/Badge';
import {
  Table,
  Thead,
  Tbody,
  Tr,
  Th,
  Td,
} from '../../../components/common/Table';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { LoadingState } from '../../../components/feedback/LoadingState';
import { ErrorState } from '../../../components/feedback/ErrorState';
import { EmptyState } from '../../../components/feedback/EmptyState';
import {
  Users,
  Plus,
  Search,
  Building2,
  Phone,
  MapPin,
  Eye,
  Edit,
  Trash2,
  RefreshCw,
  ChevronLeft,
  ChevronRight,
  AlertTriangle,
  Store,
} from 'lucide-react';

export function FarmersListPage() {
  const queryClient = useQueryClient();
  const { user, isDealer, isOrgAdmin, isManager } = useAuth();
  const canManage = isOrgAdmin || isManager || isDealer;

  // Search & Filter State
  const [searchInput, setSearchInput] = useState('');
  const [selectedDealerId, setSelectedDealerId] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(0);
  const [size] = useState(15);

  const debouncedSearch = useDebounce(searchInput, 300);

  // Fetch available dealers for filtering and dealer lookup mapping
  const { data: dealersData } = useQuery({
    queryKey: ['dealers-for-farmers-filter'],
    queryFn: () => dealerService.list({ size: 100 }),
  });
  const availableDealers = dealersData?.content || [];

  const isSingleDealerContext = isDealer || availableDealers.length === 1;
  const singleDealer = isSingleDealerContext
    ? availableDealers.find((d) => Number(d.id) === Number(user?.dealerId)) || availableDealers[0]
    : null;

  // Build ID-to-name dealer map
  const dealerMap = useMemo(() => {
    const map = {};
    availableDealers.forEach((d) => {
      map[d.id] = d.name + (d.shopName ? ` (${d.shopName})` : '');
    });
    return map;
  }, [availableDealers]);

  // Fetch paginated farmers
  const effectiveFilterDealerId = isDealer
    ? user?.dealerId
    : isSingleDealerContext
    ? singleDealer?.id
    : selectedDealerId || undefined;

  const {
    data: pageData,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useQuery({
    queryKey: ['farmers-list', effectiveFilterDealerId, debouncedSearch, statusFilter, page, size],
    queryFn: () =>
      farmerService.list({
        dealerId: effectiveFilterDealerId,
        search: debouncedSearch,
        status: statusFilter === 'ALL' ? undefined : statusFilter,
        page,
        size,
        sort: 'id,desc',
      }),
  });

  // Deactivate Farmer Mutation
  const [deactivateId, setDeactivateId] = useState(null);
  const deactivateMutation = useMutation({
    mutationFn: (id) => farmerService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['farmers-list'] });
      setDeactivateId(null);
    },
  });

  const farmers = pageData?.content || [];
  const totalElements = pageData?.totalElements || 0;
  const totalPages = pageData?.totalPages || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <span className="text-xs uppercase font-bold tracking-wider text-emerald-700 bg-emerald-50 px-2.5 py-0.5 rounded-full border border-emerald-200 flex items-center gap-1.5">
              {isSingleDealerContext ? (
                <>
                  <Store className="h-3 w-3 text-emerald-600" />
                  {singleDealer?.shopName || 'Dealer Network'}
                </>
              ) : (
                'Farm Management'
              )}
            </span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight mt-1">
            {isSingleDealerContext ? 'Farmers Network' : 'Poultry Farmers'}
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            {isSingleDealerContext
              ? `Registered farm holders and farmers under ${singleDealer?.name || 'your dealer enterprise'}`
              : 'Registered farm holders, assigned dealer networks, locations, and active status'}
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
            <Link to="/farmers/new">
              <Button variant="primary" size="md" leftIcon={Plus} className="shadow-sm font-semibold">
                Register Farmer
              </Button>
            </Link>
          )}
        </div>
      </div>

      {/* Filter and Search Bar */}
      <Card>
        <CardContent className="p-4 sm:p-5">
          <div
            className={`grid grid-cols-1 ${
              isSingleDealerContext ? 'sm:grid-cols-3' : 'sm:grid-cols-3'
            } gap-3`}
          >
            <div className={isSingleDealerContext ? 'sm:col-span-2' : 'sm:col-span-1'}>
              <Input
                placeholder="Search farmer name, phone, NID, village..."
                leftIcon={Search}
                value={searchInput}
                onChange={(e) => {
                  setSearchInput(e.target.value);
                  setPage(0);
                }}
              />
            </div>

            {!isSingleDealerContext && (
              <Select
                value={selectedDealerId}
                onChange={(e) => {
                  setSelectedDealerId(e.target.value);
                  setPage(0);
                }}
              >
                <option value="">All Assigned Dealers</option>
                {availableDealers.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} {d.shopName ? `(${d.shopName})` : ''}
                  </option>
                ))}
              </Select>
            )}

            <Select
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
            >
              <option value="ALL">All Statuses</option>
              <option value="ACTIVE">ACTIVE Only</option>
              <option value="INACTIVE">INACTIVE Only</option>
            </Select>
          </div>
        </CardContent>
      </Card>

      {/* Farmers Data Table */}
      <Card>
        <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
          <CardTitle className="text-base flex items-center gap-2">
            <Users className="h-4 w-4 text-brand-600" />
            Farmers Directory ({totalElements})
          </CardTitle>
          {isSingleDealerContext && singleDealer && (
            <div className="text-xs text-slate-500 font-medium hidden sm:flex items-center gap-1.5">
              <Building2 className="h-3.5 w-3.5 text-brand-600" />
              Enterprise: <span className="font-bold text-slate-800">{singleDealer.name}</span>
            </div>
          )}
        </CardHeader>

        {isLoading ? (
          <LoadingState message="Loading farmers directory from backend..." />
        ) : isError ? (
          <ErrorState
            title="Failed to Load Farmers"
            message={error?.message || 'Could not fetch farmers from server.'}
            onRetry={refetch}
          />
        ) : farmers.length === 0 ? (
          <EmptyState
            icon={Users}
            title="No Farmers Found"
            description={
              searchInput || statusFilter !== 'ALL' || selectedDealerId
                ? 'No farmers match your filter criteria. Try clearing search filters.'
                : 'No farmers have been registered in this network yet.'
            }
            actionLabel={canManage ? 'Register First Farmer' : undefined}
            onAction={canManage ? () => (window.location.href = '/farmers/new') : undefined}
          />
        ) : (
          <>
            <div className="overflow-x-auto">
              <Table>
                <Thead>
                  <Tr>
                    <Th>Farmer Name</Th>
                    {!isSingleDealerContext && <Th>Assigned Dealer</Th>}
                    <Th>Contact Phone</Th>
                    <Th>Village / Location</Th>
                    <Th>Status</Th>
                    <Th className="text-right">Actions</Th>
                  </Tr>
                </Thead>
                <Tbody>
                  {farmers.map((farmer) => (
                    <Tr key={farmer.id}>
                      {/* Name & NID */}
                      <Td>
                        <div className="font-bold text-slate-900">{farmer.name}</div>
                        {farmer.nid && (
                          <div className="text-[11px] font-mono text-slate-400 mt-0.5">
                            NID: {farmer.nid}
                          </div>
                        )}
                        {farmer.username && (
                          <div className="text-[11px] font-mono text-brand-600 font-medium">
                            @{farmer.username}
                          </div>
                        )}
                      </Td>

                      {/* Assigned Dealer (Only displayed in multi-dealer company mode) */}
                      {!isSingleDealerContext && (
                        <Td>
                          {farmer.dealerId ? (
                            <Link
                              to={`/dealers/${farmer.dealerId}`}
                              className="inline-flex items-center gap-1.5 text-xs font-semibold text-brand-600 hover:text-brand-800 hover:underline"
                            >
                              <Building2 className="h-3.5 w-3.5 text-slate-400" />
                              {dealerMap[farmer.dealerId] || `Dealer #${farmer.dealerId}`}
                            </Link>
                          ) : (
                            <span className="text-slate-400 text-xs">—</span>
                          )}
                        </Td>
                      )}

                      {/* Contact */}
                      <Td>
                        {farmer.phone ? (
                          <div className="flex items-center gap-1.5 text-xs text-slate-700 font-medium">
                            <Phone className="h-3.5 w-3.5 text-slate-400" />
                            {farmer.phone}
                          </div>
                        ) : (
                          <span className="text-slate-400 text-xs">—</span>
                        )}
                      </Td>

                      {/* Village / Address */}
                      <Td>
                        <div className="flex items-center gap-1 text-xs text-slate-600">
                          <MapPin className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                          <span>{farmer.village || farmer.address || '—'}</span>
                        </div>
                      </Td>

                      {/* Status */}
                      <Td>
                        <Badge
                          variant={farmer.status === 'ACTIVE' ? 'success' : 'danger'}
                          size="sm"
                        >
                          {farmer.status}
                        </Badge>
                      </Td>

                      {/* Action Links */}
                      <Td className="text-right">
                        <div className="flex items-center justify-end gap-1.5">
                          <Link to={`/farmers/${farmer.id}`}>
                            <Button
                              variant="outline"
                              size="sm"
                              className="h-8 w-8 p-0"
                              title="View Farmer Ledger & Details"
                            >
                              <Eye className="h-3.5 w-3.5 text-slate-600" />
                            </Button>
                          </Link>

                          {canManage && (
                            <>
                              <Link to={`/farmers/${farmer.id}/edit`}>
                                <Button
                                  variant="outline"
                                  size="sm"
                                  className="h-8 w-8 p-0"
                                  title="Edit Farmer"
                                >
                                  <Edit className="h-3.5 w-3.5 text-slate-600" />
                                </Button>
                              </Link>

                              {farmer.status === 'ACTIVE' && (
                                <Button
                                  variant="outline"
                                  size="sm"
                                  className="h-8 w-8 p-0 text-red-600 hover:bg-red-50 hover:border-red-200"
                                  title="Deactivate Farmer"
                                  onClick={() => setDeactivateId(farmer.id)}
                                >
                                  <Trash2 className="h-3.5 w-3.5" />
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
            {totalPages > 1 && (
              <div className="p-4 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
                <span>
                  Showing {farmers.length} of {totalElements} farmers
                </span>

                <div className="flex items-center gap-2">
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    leftIcon={ChevronLeft}
                  >
                    Previous
                  </Button>
                  <span className="font-semibold text-slate-700">
                    Page {page + 1} of {totalPages}
                  </span>
                  <Button
                    variant="outline"
                    size="sm"
                    disabled={page >= totalPages - 1}
                    onClick={() => setPage((p) => p + 1)}
                    rightIcon={ChevronRight}
                  >
                    Next
                  </Button>
                </div>
              </div>
            )}
          </>
        )}
      </Card>

      {/* Deactivation Confirmation Modal */}
      <Modal
        isOpen={!!deactivateId}
        onClose={() => setDeactivateId(null)}
        title="Deactivate Farmer Account"
        description="Are you sure you want to deactivate this farmer profile? Their account status will be set to INACTIVE."
        maxWidth="max-w-md"
      >
        {deactivateId && (
          <div className="space-y-4">
            <div className="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 text-xs flex items-start gap-2.5">
              <AlertTriangle className="h-4 w-4 text-amber-600 shrink-0 mt-0.5" />
              <div>
                Farmer account will be marked as <strong>INACTIVE</strong> and portal login access will be suspended.
              </div>
            </div>

            <ModalFooter>
              <Button
                variant="outline"
                size="md"
                onClick={() => setDeactivateId(null)}
                disabled={deactivateMutation.isPending}
              >
                Cancel
              </Button>
              <Button
                variant="danger"
                size="md"
                onClick={() => deactivateMutation.mutate(deactivateId)}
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

export default FarmersListPage;
