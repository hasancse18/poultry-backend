import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { organizationService } from '../../../services/organizationService';
import { usePagination } from '../../../hooks/usePagination';
import { useDebounce } from '../../../hooks/useDebounce';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableCell, TableLoading, TableEmpty } from '../../../components/common/Table';
import { Pagination } from '../../../components/common/Pagination';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { formatDate } from '../../../utils/formatters';
import {
  Building2,
  Plus,
  Search,
  RefreshCw,
  AlertCircle,
  Eye,
  Trash2,
  CheckCircle,
} from 'lucide-react';
import { Link } from 'react-router-dom';

export function OrganizationsListPage() {
  const queryClient = useQueryClient();
  const [searchInput, setSearchInput] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [deactivatingOrg, setDeactivatingOrg] = useState(null);

  const debouncedSearch = useDebounce(searchInput, 300);
  const { page, size, setPage, setSize } = usePagination(15);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['super-admin', 'organizations-list', debouncedSearch, statusFilter, page, size],
    queryFn: () =>
      organizationService.list({
        search: debouncedSearch,
        status: statusFilter || undefined,
        page,
        size,
        sort: 'id,asc',
      }),
  });

  const deactivateMutation = useMutation({
    mutationFn: (id) => organizationService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['super-admin'] });
      setDeactivatingOrg(null);
    },
  });

  const organizations = data?.content || [];
  const totalPages = data?.totalPages || 0;
  const totalElements = data?.totalElements || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">
            Organization Registry
          </h1>
          <p className="mt-1 text-xs sm:text-sm text-slate-500">
            Manage multi-tenant business organizations and initial administration credentials
          </p>
        </div>

        <div className="flex items-center gap-3">
          <Link to="/super-admin/organizations/new">
            <Button variant="primary" size="md" leftIcon={Plus} className="shadow-sm">
              New Organization
            </Button>
          </Link>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <Card>
        <CardHeader className="p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
          <div className="relative w-full md:w-80">
            <Input
              placeholder="Search by name, code, contact..."
              leftIcon={Search}
              value={searchInput}
              onChange={(e) => {
                setSearchInput(e.target.value);
                setPage(0);
              }}
              className="h-9 text-xs"
            />
          </div>

          <div className="flex items-center gap-2">
            {/* Status Filter Buttons */}
            <div className="flex rounded-lg bg-slate-100 p-0.5 text-xs font-medium">
              {[
                { label: 'All Statuses', value: '' },
                { label: 'Active', value: 'ACTIVE' },
                { label: 'Inactive', value: 'INACTIVE' },
              ].map((tab) => (
                <button
                  key={tab.value}
                  onClick={() => {
                    setStatusFilter(tab.value);
                    setPage(0);
                  }}
                  className={`px-3 py-1.5 rounded-md transition-all ${
                    statusFilter === tab.value
                      ? 'bg-white text-slate-900 shadow-xs font-semibold'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <button
              onClick={() => refetch()}
              className="p-2 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
              title="Refresh list"
            >
              <RefreshCw className="h-4 w-4" />
            </button>
          </div>
        </CardHeader>

        <CardContent className="p-0">
          {isError ? (
            <div className="p-8 text-center space-y-2">
              <AlertCircle className="h-8 w-8 text-red-500 mx-auto" />
              <p className="text-sm font-medium text-red-600">
                {error?.message || 'Failed to load organization registry'}
              </p>
              <Button variant="outline" size="sm" onClick={() => refetch()}>
                Retry
              </Button>
            </div>
          ) : (
            <>
              <TableContainer className="border-none shadow-none rounded-none">
                <TableHeader>
                  <TableRow hover={false}>
                    <TableHead>Code</TableHead>
                    <TableHead>Organization Name</TableHead>
                    <TableHead>Type</TableHead>
                    <TableHead>Contact Person</TableHead>
                    <TableHead>Initial Admin</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Created Date</TableHead>
                    <TableHead align="right">Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {isLoading ? (
                    <TableLoading colSpan={8} rows={5} />
                  ) : organizations.length === 0 ? (
                    <TableEmpty
                      colSpan={8}
                      message="No organizations matched the selected query filter."
                    />
                  ) : (
                    organizations.map((org) => (
                      <TableRow key={org.id}>
                        <TableCell className="font-mono font-semibold text-xs text-brand-700">
                          {org.code}
                        </TableCell>
                        <TableCell className="text-xs font-medium text-slate-900">
                          {org.name}
                        </TableCell>
                        <TableCell>
                          <Badge
                            variant={org.type === 'POULTRY_COMPANY' ? 'brand' : 'warning'}
                            size="sm"
                          >
                            {org.type === 'POULTRY_COMPANY' ? 'Company' : 'Dealer'}
                          </Badge>
                        </TableCell>
                        <TableCell className="text-xs text-slate-600">
                          <span className="block font-medium text-slate-800">
                            {org.contactName || '—'}
                          </span>
                          <span className="block text-[11px] text-slate-400">
                            {org.contactEmail || org.contactPhone || ''}
                          </span>
                        </TableCell>
                        <TableCell className="font-mono text-xs text-slate-600">
                          {org.adminUsername ? `@${org.adminUsername}` : '—'}
                        </TableCell>
                        <TableCell>
                          <Badge
                            variant={org.status === 'ACTIVE' ? 'success' : 'danger'}
                            size="sm"
                          >
                            {org.status}
                          </Badge>
                        </TableCell>
                        <TableCell className="text-xs text-slate-500">
                          {formatDate(org.createdAt)}
                        </TableCell>
                        <TableCell align="right">
                          <div className="flex items-center justify-end gap-1">
                            <Link to={`/super-admin/organizations/${org.id}`}>
                              <Button
                                variant="outline"
                                size="sm"
                                className="h-8 px-2.5 text-xs"
                                leftIcon={Eye}
                              >
                                Details
                              </Button>
                            </Link>

                            {org.status === 'ACTIVE' && (
                              <Button
                                variant="ghost"
                                size="sm"
                                className="h-8 px-2 text-xs text-red-600 hover:text-red-700 hover:bg-red-50"
                                onClick={() => setDeactivatingOrg(org)}
                                title="Deactivate organization"
                              >
                                <Trash2 className="h-3.5 w-3.5" />
                              </Button>
                            )}
                          </div>
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </TableContainer>

              <Pagination
                page={page}
                totalPages={totalPages}
                totalElements={totalElements}
                size={size}
                onPageChange={setPage}
                onSizeChange={setSize}
              />
            </>
          )}
        </CardContent>
      </Card>

      {/* Deactivate Confirmation Modal */}
      <Modal
        isOpen={!!deactivatingOrg}
        onClose={() => setDeactivatingOrg(null)}
        title="Deactivate Organization"
        description="Are you sure you want to deactivate this organization? Users in this organization will no longer be able to log in."
      >
        <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1">
          <p>
            <strong>Name:</strong> {deactivatingOrg?.name}
          </p>
          <p>
            <strong>Code:</strong> <span className="font-mono">{deactivatingOrg?.code}</span>
          </p>
        </div>

        <ModalFooter>
          <Button
            variant="outline"
            size="md"
            onClick={() => setDeactivatingOrg(null)}
            disabled={deactivateMutation.isPending}
          >
            Cancel
          </Button>
          <Button
            variant="danger"
            size="md"
            onClick={() => deactivateMutation.mutate(deactivatingOrg.id)}
            isLoading={deactivateMutation.isPending}
          >
            Deactivate Organization
          </Button>
        </ModalFooter>
      </Modal>
    </div>
  );
}

export default OrganizationsListPage;
