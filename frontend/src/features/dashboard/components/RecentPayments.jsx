import React, { useState, useEffect } from 'react';
import { useFarmerPayments, useFarmerList } from '../hooks/useDashboardData';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableCell, TableLoading, TableEmpty } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { formatCurrency, formatDate, getStatusBadgeConfig } from '../../../utils/formatters';
import { CreditCard, ArrowUpRight, AlertCircle, RefreshCw } from 'lucide-react';
import { Link } from 'react-router-dom';

export function RecentPayments() {
  const { user } = useAuth();
  const { data: farmersData } = useFarmerList();

  const farmers = farmersData?.content || [];
  const defaultFarmerId = user?.farmerId || (farmers[0]?.id ? String(farmers[0].id) : '');

  const [selectedFarmerId, setSelectedFarmerId] = useState(defaultFarmerId);

  useEffect(() => {
    if (!selectedFarmerId && (user?.farmerId || farmers[0]?.id)) {
      setSelectedFarmerId(String(user?.farmerId || farmers[0]?.id));
    }
  }, [user, farmers, selectedFarmerId]);

  const { data, isLoading, isError, error, refetch } = useFarmerPayments(selectedFarmerId);

  const payments = data?.content || [];

  return (
    <Card className="h-full flex flex-col">
      <CardHeader className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3 space-y-0">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-emerald-50 text-emerald-700">
            <CreditCard className="h-4 w-4" />
          </div>
          <div>
            <CardTitle>Recent Farmer Payments</CardTitle>
            <p className="text-xs text-slate-500">Settlements recorded in farmer ledger</p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          {/* Farmer selector when user is admin/dealer */}
          {!user?.farmerId && farmers.length > 0 && (
            <select
              value={selectedFarmerId}
              onChange={(e) => setSelectedFarmerId(e.target.value)}
              className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs text-slate-700 focus:border-brand-500 focus:outline-none"
            >
              {farmers.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.name} (#{f.id})
                </option>
              ))}
            </select>
          )}

          <button
            onClick={() => refetch()}
            className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
            title="Refresh payments"
          >
            <RefreshCw className="h-3.5 w-3.5" />
          </button>
          <Link to="/payments">
            <Button variant="ghost" size="sm" className="text-xs gap-1 text-brand-600">
              View All <ArrowUpRight className="h-3.5 w-3.5" />
            </Button>
          </Link>
        </div>
      </CardHeader>

      <CardContent className="p-0 flex-1 flex flex-col justify-between">
        {isError ? (
          <div className="p-6 text-center space-y-2">
            <AlertCircle className="h-6 w-6 text-red-500 mx-auto" />
            <p className="text-xs font-medium text-red-600">
              {error?.message || 'Failed to load payments'}
            </p>
            <Button variant="outline" size="sm" onClick={() => refetch()}>
              Retry
            </Button>
          </div>
        ) : !selectedFarmerId ? (
          <div className="p-8 text-center text-xs text-slate-500">
            No farmer records available to query payments.
          </div>
        ) : (
          <TableContainer className="border-none shadow-none rounded-none">
            <TableHeader>
              <TableRow hover={false}>
                <TableHead>Reference / ID</TableHead>
                <TableHead>Date</TableHead>
                <TableHead>Amount</TableHead>
                <TableHead>Status</TableHead>
                <TableHead align="right">Type</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {isLoading ? (
                <TableLoading colSpan={5} rows={3} />
              ) : payments.length === 0 ? (
                <TableEmpty
                  colSpan={5}
                  message="No payment transactions recorded for this farmer."
                />
              ) : (
                payments.map((pmt) => {
                  const badge = getStatusBadgeConfig(pmt.status);
                  return (
                    <TableRow key={pmt.id}>
                      <TableCell className="font-medium font-mono text-xs text-slate-900">
                        {pmt.referenceNumber || `#${pmt.id}`}
                      </TableCell>
                      <TableCell className="text-xs text-slate-500">
                        {formatDate(pmt.paymentDate || pmt.createdAt)}
                      </TableCell>
                      <TableCell className="font-semibold text-xs text-slate-900">
                        {formatCurrency(pmt.amount)}
                      </TableCell>
                      <TableCell>
                        <Badge variant={badge.variant} size="sm">
                          {badge.label}
                        </Badge>
                      </TableCell>
                      <TableCell align="right">
                        {pmt.reversalOfId ? (
                          <Badge variant="info" size="sm">
                            Reversal
                          </Badge>
                        ) : (
                          <span className="text-xs text-slate-400">Payment</span>
                        )}
                      </TableCell>
                    </TableRow>
                  );
                })
              )}
            </TableBody>
          </TableContainer>
        )}

        <div className="p-3 bg-slate-50/60 border-t border-slate-100 text-[11px] text-slate-400 font-mono">
          Endpoint: GET /api/v1/farmers/{'{farmerId}'}/payments
        </div>
      </CardContent>
    </Card>
  );
}

export default RecentPayments;
