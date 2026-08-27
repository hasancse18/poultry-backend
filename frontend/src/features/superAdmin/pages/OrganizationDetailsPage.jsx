import React, { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { organizationUpdateSchema } from '../../../schemas/organizationSchemas';
import { organizationService } from '../../../services/organizationService';
import { userService } from '../../../services/userService';
import { ResetPasswordModal } from '../../users/components/ResetPasswordModal';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { Badge } from '../../../components/common/Badge';
import { Modal, ModalFooter } from '../../../components/common/Modal';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../../components/common/Table';
import { ROLE_LABELS } from '../../../constants/roles';
import { formatDate } from '../../../utils/formatters';
import {
  Building2,
  ArrowLeft,
  Edit2,
  Trash2,
  Save,
  CheckCircle,
  AlertCircle,
  Calendar,
  Shield,
  User,
  Mail,
  Phone,
  MapPin,
  KeyRound,
  Users,
} from 'lucide-react';

export function OrganizationDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [isEditing, setIsEditing] = useState(false);
  const [showDeactivateModal, setShowDeactivateModal] = useState(false);
  const [saveSuccess, setSaveSuccess] = useState(false);
  const [serverError, setServerError] = useState('');
  const [userToResetPassword, setUserToResetPassword] = useState(null);

  const { data: org, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['super-admin', 'organization', id],
    queryFn: () => organizationService.get(id),
    enabled: !!id,
  });

  // Fetch users of this organization for Super Admin management
  const { data: usersData, isLoading: isUsersLoading } = useQuery({
    queryKey: ['super-admin', 'organization-users', id],
    queryFn: () => userService.list({ organizationId: id, size: 50 }),
    enabled: !!id,
  });
  const orgUsers = usersData?.content || [];

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isDirty },
  } = useForm({
    resolver: zodResolver(organizationUpdateSchema),
    defaultValues: {
      name: '',
      code: '',
      contactName: '',
      contactEmail: '',
      contactPhone: '',
      address: '',
    },
  });

  useEffect(() => {
    if (org) {
      reset({
        name: org.name || '',
        code: org.code || '',
        contactName: org.contactName || '',
        contactEmail: org.contactEmail || '',
        contactPhone: org.contactPhone || '',
        address: org.address || '',
      });
    }
  }, [org, reset]);

  const updateMutation = useMutation({
    mutationFn: (payload) => organizationService.update(id, payload),
    onSuccess: (updatedOrg) => {
      queryClient.setQueryData(['super-admin', 'organization', id], updatedOrg);
      queryClient.invalidateQueries({ queryKey: ['super-admin'] });
      setIsEditing(false);
      setSaveSuccess(true);
      setTimeout(() => setSaveSuccess(false), 3000);
    },
    onError: (err) => {
      setServerError(err.message || 'Failed to update organization');
    },
  });

  const deactivateMutation = useMutation({
    mutationFn: () => organizationService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['super-admin'] });
      setShowDeactivateModal(false);
      refetch();
    },
  });

  const onSubmit = (formData) => {
    setServerError('');
    updateMutation.mutate(formData);
  };

  if (isLoading) {
    return (
      <div className="flex items-center justify-center min-h-[400px]">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-brand-600"></div>
      </div>
    );
  }

  if (isError) {
    return (
      <div className="p-8 text-center bg-red-50 rounded-2xl border border-red-200 text-red-800 space-y-4">
        <AlertCircle className="h-10 w-10 text-red-600 mx-auto" />
        <h3 className="text-lg font-bold">Failed to load organization</h3>
        <p className="text-sm">{error?.message || 'Organization not found or accessible.'}</p>
        <Button variant="outline" onClick={() => navigate('/super-admin/organizations')}>
          Back to Organizations
        </Button>
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-in fade-in duration-200">
      {/* Top Header / Breadcrumb */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/super-admin/organizations">
            <Button variant="outline" size="sm" className="h-9 w-9 p-0" title="Back to Organizations">
              <ArrowLeft className="h-4 w-4" />
            </Button>
          </Link>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="text-2xl font-extrabold text-slate-900 tracking-tight">{org.name}</h1>
              <Badge variant={org.status === 'ACTIVE' ? 'success' : 'danger'}>
                {org.status}
              </Badge>
            </div>
            <p className="text-xs text-slate-500 font-mono">Code: {org.code} · ID: #{org.id}</p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          {!isEditing ? (
            <>
              <Button
                variant="outline"
                size="md"
                leftIcon={Edit2}
                onClick={() => setIsEditing(true)}
              >
                Edit Profile
              </Button>
              {org.status === 'ACTIVE' && (
                <Button
                  variant="danger"
                  size="md"
                  leftIcon={Trash2}
                  onClick={() => setShowDeactivateModal(true)}
                >
                  Deactivate
                </Button>
              )}
            </>
          ) : (
            <Button
              variant="outline"
              size="md"
              onClick={() => {
                setIsEditing(false);
                reset();
              }}
            >
              Cancel Edit
            </Button>
          )}
        </div>
      </div>

      {/* Success Notification */}
      {saveSuccess && (
        <div className="flex items-center gap-2.5 p-4 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-semibold animate-in fade-in">
          <CheckCircle className="h-4 w-4 text-emerald-600 shrink-0" />
          <span>Organization settings saved successfully!</span>
        </div>
      )}

      {/* Server Error Alert */}
      {serverError && (
        <div className="flex items-center gap-2.5 p-4 rounded-xl bg-red-50 border border-red-200 text-red-800 text-xs font-semibold animate-in fade-in">
          <AlertCircle className="h-4 w-4 text-red-600 shrink-0" />
          <span>{serverError}</span>
        </div>
      )}

      {/* Organization Details Card */}
      <Card>
        <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
          <CardTitle className="text-base flex items-center gap-2">
            <Building2 className="h-4 w-4 text-brand-600" />
            Organization Profile
          </CardTitle>
          <span className="text-xs text-slate-400">Tenant #{org.id}</span>
        </CardHeader>

        <CardContent className="p-6">
          {isEditing ? (
            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Organization Name"
                  error={errors.name?.message}
                  required
                  {...register('name')}
                />
                <Input
                  label="Unique Tenant Code"
                  error={errors.code?.message}
                  required
                  {...register('code')}
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <Input
                  label="Contact Person Name"
                  error={errors.contactName?.message}
                  {...register('contactName')}
                />
                <Input
                  label="Contact Email"
                  type="email"
                  error={errors.contactEmail?.message}
                  {...register('contactEmail')}
                />
                <Input
                  label="Contact Phone"
                  error={errors.contactPhone?.message}
                  {...register('contactPhone')}
                />
              </div>

              <Input
                label="Physical Address"
                error={errors.address?.message}
                {...register('address')}
              />

              <div className="pt-3 border-t border-slate-100 flex justify-end gap-2">
                <Button
                  type="button"
                  variant="outline"
                  size="md"
                  onClick={() => setIsEditing(false)}
                >
                  Cancel
                </Button>
                <Button
                  type="submit"
                  variant="primary"
                  size="md"
                  leftIcon={Save}
                  isLoading={updateMutation.isPending}
                  disabled={!isDirty}
                >
                  Save Changes
                </Button>
              </div>
            </form>
          ) : (
            <div className="space-y-5">
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 text-xs">
                <div className="space-y-1">
                  <span className="text-slate-400 font-medium flex items-center gap-1">
                    <Building2 className="h-3.5 w-3.5" /> Organization Name
                  </span>
                  <p className="font-semibold text-slate-900 text-sm">{org.name}</p>
                </div>

                <div className="space-y-1">
                  <span className="text-slate-400 font-medium flex items-center gap-1">
                    <Shield className="h-3.5 w-3.5" /> Tenant Code
                  </span>
                  <p className="font-mono font-bold text-brand-700 text-sm">{org.code}</p>
                </div>

                <div className="space-y-1">
                  <span className="text-slate-400 font-medium flex items-center gap-1">
                    <User className="h-3.5 w-3.5" /> Contact Person
                  </span>
                  <p className="font-medium text-slate-800">{org.contactName || '—'}</p>
                </div>

                <div className="space-y-1">
                  <span className="text-slate-400 font-medium flex items-center gap-1">
                    <Mail className="h-3.5 w-3.5" /> Contact Email
                  </span>
                  <p className="text-slate-800">{org.contactEmail || '—'}</p>
                </div>

                <div className="space-y-1">
                  <span className="text-slate-400 font-medium flex items-center gap-1">
                    <Phone className="h-3.5 w-3.5" /> Contact Phone
                  </span>
                  <p className="text-slate-800">{org.contactPhone || '—'}</p>
                </div>

                <div className="space-y-1">
                  <span className="text-slate-400 font-medium flex items-center gap-1">
                    <MapPin className="h-3.5 w-3.5" /> Office Address
                  </span>
                  <p className="text-slate-800">{org.address || '—'}</p>
                </div>
              </div>

              {/* Initial Administrator Details Box */}
              <div className="p-4 rounded-xl bg-slate-50 border border-slate-200/80 space-y-2 text-xs flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
                <div>
                  <h4 className="font-bold text-slate-900 uppercase tracking-wider text-[11px] text-brand-700">
                    Provisioned Administrator Record
                  </h4>
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 mt-1.5">
                    <div>
                      <span className="text-slate-400 block">Admin Username:</span>
                      <span className="font-mono font-bold text-slate-900">
                        {org.adminUsername ? `@${org.adminUsername}` : '—'}
                      </span>
                    </div>
                    <div>
                      <span className="text-slate-400 block">Admin User ID:</span>
                      <span className="font-mono text-slate-700">
                        {org.adminUserId ? `#${org.adminUserId}` : '—'}
                      </span>
                    </div>
                    <div>
                      <span className="text-slate-400 block">Linked Dealer ID:</span>
                      <span className="font-mono text-slate-700">
                        {org.dealerId ? `#${org.dealerId}` : 'None'}
                      </span>
                    </div>
                  </div>
                </div>

                {org.adminUserId && (
                  <Button
                    type="button"
                    variant="outline"
                    size="sm"
                    className="shrink-0 text-xs font-semibold text-brand-700 border-brand-200 hover:bg-brand-50"
                    leftIcon={KeyRound}
                    onClick={() =>
                      setUserToResetPassword({
                        id: org.adminUserId,
                        username: org.adminUsername,
                      })
                    }
                  >
                    Reset Admin Password
                  </Button>
                )}
              </div>

              {/* Timestamps */}
              <div className="flex flex-wrap items-center justify-between text-[11px] text-slate-400 pt-3 border-t border-slate-100">
                <span className="flex items-center gap-1">
                  <Calendar className="h-3.5 w-3.5" /> Created: {formatDate(org.createdAt)}
                </span>
                <span>Last Updated: {formatDate(org.updatedAt)}</span>
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      {/* Organization Users Directory & Password Management */}
      <Card>
        <CardHeader className="p-5 border-b border-slate-100 flex flex-row items-center justify-between">
          <CardTitle className="text-base flex items-center gap-2">
            <Users className="h-4 w-4 text-brand-600" />
            Organization Users &amp; Member Access ({orgUsers.length})
          </CardTitle>
          <span className="text-xs text-slate-500">
            Super Admin global user &amp; password control
          </span>
        </CardHeader>

        {isUsersLoading ? (
          <div className="p-6 text-center text-xs text-slate-500">
            Loading tenant users...
          </div>
        ) : orgUsers.length === 0 ? (
          <div className="p-6 text-center text-xs text-slate-500">
            No registered users found in this organization tenant.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <Table>
              <Thead>
                <Tr>
                  <Th>User Account</Th>
                  <Th>Assigned Roles</Th>
                  <Th>Contact</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Super Admin Control</Th>
                </Tr>
              </Thead>
              <Tbody>
                {orgUsers.map((u) => (
                  <Tr key={u.id}>
                    <Td>
                      <div className="font-bold text-slate-900 font-mono">@{u.username}</div>
                      <div className="text-xs text-slate-500">{u.fullName || '—'}</div>
                    </Td>

                    <Td>
                      <div className="flex flex-wrap gap-1">
                        {u.roles?.map((role) => (
                          <Badge key={role} variant="primary" size="sm">
                            {ROLE_LABELS[role] || role}
                          </Badge>
                        ))}
                      </div>
                    </Td>

                    <Td className="text-xs text-slate-600">
                      <div>{u.email || '—'}</div>
                      <div className="text-slate-400">{u.phone || ''}</div>
                    </Td>

                    <Td>
                      <Badge variant={u.status === 'ACTIVE' ? 'success' : 'danger'} size="sm">
                        {u.status}
                      </Badge>
                    </Td>

                    <Td className="text-right">
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        className="text-xs font-semibold text-brand-700 border-brand-200 hover:bg-brand-50"
                        leftIcon={KeyRound}
                        onClick={() => setUserToResetPassword(u)}
                      >
                        Reset Password
                      </Button>
                    </Td>
                  </Tr>
                ))}
              </Tbody>
            </Table>
          </div>
        )}
      </Card>

      {/* Deactivation Modal */}
      <Modal
        isOpen={showDeactivateModal}
        onClose={() => setShowDeactivateModal(false)}
        title="Deactivate Organization"
        description="Are you sure you want to deactivate this organization? Users in this tenant will immediately lose access."
      >
        <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-xs space-y-1">
          <p><strong>Name:</strong> {org.name}</p>
          <p><strong>Code:</strong> <span className="font-mono">{org.code}</span></p>
        </div>

        <ModalFooter>
          <Button
            variant="outline"
            size="md"
            onClick={() => setShowDeactivateModal(false)}
            disabled={deactivateMutation.isPending}
          >
            Cancel
          </Button>
          <Button
            variant="danger"
            size="md"
            onClick={() => deactivateMutation.mutate()}
            isLoading={deactivateMutation.isPending}
          >
            Confirm Deactivation
          </Button>
        </ModalFooter>
      </Modal>

      {/* Super Admin Password Reset Modal */}
      {userToResetPassword && (
        <ResetPasswordModal
          isOpen={!!userToResetPassword}
          onClose={() => setUserToResetPassword(null)}
          user={userToResetPassword}
        />
      )}
    </div>
  );
}

export default OrganizationDetailsPage;
