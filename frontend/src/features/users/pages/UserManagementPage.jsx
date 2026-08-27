import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { userService } from '../../../services/userService';
import { usePagination } from '../../../hooks/usePagination';
import { useDebounce } from '../../../hooks/useDebounce';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableCell, TableLoading, TableEmpty } from '../../../components/common/Table';
import { Pagination } from '../../../components/common/Pagination';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { CreateUserModal } from '../components/CreateUserModal';
import { EditUserModal } from '../components/EditUserModal';
import { ResetPasswordModal } from '../components/ResetPasswordModal';
import { ROLE_LABELS } from '../../../constants/roles';
import { formatDate } from '../../../utils/formatters';
import {
  Users,
  UserPlus,
  Search,
  RefreshCw,
  AlertCircle,
  Edit2,
  KeyRound,
  Trash2,
  Building,
} from 'lucide-react';

export function UserManagementPage() {
  const { user: currentUser } = useAuth();
  const queryClient = useQueryClient();

  const [searchInput, setSearchInput] = useState('');
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [resettingUser, setResettingUser] = useState(null);
  const [deactivatingUser, setDeactivatingUser] = useState(null);

  const debouncedSearch = useDebounce(searchInput, 300);
  const { page, size, setPage, setSize } = usePagination(15);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['organization-users', debouncedSearch, page, size],
    queryFn: () =>
      userService.list({
        search: debouncedSearch,
        page,
        size,
        sort: 'id,asc',
      }),
  });

  const deactivateMutation = useMutation({
    mutationFn: (id) => userService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['organization-users'] });
      setDeactivatingUser(null);
    },
  });

  const users = data?.content || [];
  const totalPages = data?.totalPages || 0;
  const totalElements = data?.totalElements || 0;

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2 mb-1">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider flex items-center gap-1">
              <Building className="h-3.5 w-3.5" />
              Tenant Org #{currentUser?.organizationId || 'Current'}
            </span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">
            Organization User Management
          </h1>
          <p className="text-xs sm:text-sm text-slate-500">
            Create, manage, and configure role-based access for tenant team members
          </p>
        </div>

        <div className="flex items-center gap-3">
          <Button
            variant="primary"
            size="md"
            leftIcon={UserPlus}
            onClick={() => setShowCreateModal(true)}
            className="shadow-sm"
          >
            Add Member
          </Button>
        </div>
      </div>

      {/* Search & Filter Bar */}
      <Card>
        <CardHeader className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="relative w-full sm:w-80">
            <Input
              placeholder="Search by username, name, email..."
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
            <button
              onClick={() => refetch()}
              className="p-2 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
              title="Refresh users"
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
                {error?.message || 'Failed to load organization users'}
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
                    <TableHead>Username</TableHead>
                    <TableHead>Full Name</TableHead>
                    <TableHead>Contact</TableHead>
                    <TableHead>Assigned Roles</TableHead>
                    <TableHead>Status</TableHead>
                    <TableHead>Created</TableHead>
                    <TableHead align="right">Actions</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {isLoading ? (
                    <TableLoading colSpan={7} rows={5} />
                  ) : users.length === 0 ? (
                    <TableEmpty
                      colSpan={7}
                      message="No users found in this organization tenant."
                    />
                  ) : (
                    users.map((u) => (
                      <TableRow key={u.id}>
                        <TableCell className="font-mono font-semibold text-xs text-slate-900">
                          @{u.username}
                        </TableCell>
                        <TableCell className="text-xs font-medium text-slate-800">
                          {u.fullName}
                        </TableCell>
                        <TableCell className="text-xs text-slate-500">
                          <span className="block">{u.email || '—'}</span>
                          <span className="block text-[11px] text-slate-400">{u.phone || ''}</span>
                        </TableCell>
                        <TableCell>
                          <div className="flex flex-wrap gap-1">
                            {Array.from(u.roles || []).map((r) => (
                              <Badge key={r} variant="brand" size="sm">
                                {ROLE_LABELS[r] || r}
                              </Badge>
                            ))}
                          </div>
                        </TableCell>
                        <TableCell>
                          <Badge
                            variant={u.status === 'ACTIVE' ? 'success' : 'danger'}
                            size="sm"
                          >
                            {u.status}
                          </Badge>
                        </TableCell>
                        <TableCell className="text-xs text-slate-500">
                          {formatDate(u.createdAt)}
                        </TableCell>
                        <TableCell align="right">
                          <div className="flex items-center justify-end gap-1">
                            <Button
                              variant="ghost"
                              size="sm"
                              className="h-8 px-2 text-slate-600 hover:text-slate-900"
                              onClick={() => setEditingUser(u)}
                              title="Edit user details and roles"
                            >
                              <Edit2 className="h-3.5 w-3.5" />
                            </Button>

                            <Button
                              variant="ghost"
                              size="sm"
                              className="h-8 px-2 text-slate-600 hover:text-brand-600"
                              onClick={() => setResettingUser(u)}
                              title="Reset user password"
                            >
                              <KeyRound className="h-3.5 w-3.5" />
                            </Button>

                            {u.status === 'ACTIVE' && u.id !== currentUser?.id && (
                              <Button
                                variant="ghost"
                                size="sm"
                                className="h-8 px-2 text-red-600 hover:text-red-700 hover:bg-red-50"
                                onClick={() => setDeactivatingUser(u)}
                                title="Deactivate user"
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

      {/* 1. Create User Modal */}
      <CreateUserModal
        isOpen={showCreateModal}
        onClose={() => setShowCreateModal(false)}
      />

      {/* 2. Edit User Modal */}
      {editingUser && (
        <EditUserModal
          isOpen={!!editingUser}
          onClose={() => setEditingUser(null)}
          user={editingUser}
        />
      )}

      {/* 3. Reset Password Modal */}
      {resettingUser && (
        <ResetPasswordModal
          isOpen={!!resettingUser}
          onClose={() => setResettingUser(null)}
          user={resettingUser}
        />
      )}

      {/* 4. Deactivate Confirmation Modal */}
      <Modal
        isOpen={!!deactivatingUser}
        onClose={() => setDeactivatingUser(null)}
        title="Deactivate Organization User"
        description="Are you sure you want to deactivate this user account? The user will immediately be blocked from logging in."
      >
        <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1">
          <p><strong>Username:</strong> @{deactivatingUser?.username}</p>
          <p><strong>Full Name:</strong> {deactivatingUser?.fullName}</p>
        </div>

        <ModalFooter>
          <Button
            variant="outline"
            size="md"
            onClick={() => setDeactivatingUser(null)}
            disabled={deactivateMutation.isPending}
          >
            Cancel
          </Button>
          <Button
            variant="danger"
            size="md"
            onClick={() => deactivateMutation.mutate(deactivatingUser.id)}
            isLoading={deactivateMutation.isPending}
          >
            Deactivate User
          </Button>
        </ModalFooter>
      </Modal>
    </div>
  );
}

export default UserManagementPage;
