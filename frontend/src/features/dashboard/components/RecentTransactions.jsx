import React from 'react';
import { useRecentTransactions } from '../hooks/useDashboardData';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableCell, TableLoading, TableEmpty } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { formatCurrency, formatDate, getStatusBadgeConfig } from '../../../utils/formatters';
import { FileText, ArrowUpRight, RefreshCw, AlertCircle } from 'lucide-react';
import { Link } from 'react-router-dom';

export function RecentTransactions() {
  const { data, isLoading, isError, error, refetch } = useRecentTransactions();

  const vouchers = data?.content || [];

  return (
    <Card className="h-full flex flex-col">
      <CardHeader className="p-5 flex flex-row items-center justify-between space-y-0">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-brand-50 text-brand-700">
            <FileText className="h-4 w-4" />
          </div>
          <div>
            <CardTitle>Recent Distribution Vouchers</CardTitle>
            <p className="text-xs text-slate-500">Feed and supplies posted to farmer ledgers</p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => refetch()}
            className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
            title="Refresh transactions"
          >
            <RefreshCw className="h-3.5 w-3.5" />
          </button>
          <Link to="/vouchers">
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
              {error?.message || 'Failed to load recent vouchers'}
            </p>
            <Button variant="outline" size="sm" onClick={() => refetch()}>
              Retry
            </Button>
          </div>
        ) : (
          <TableContainer className="border-none shadow-none rounded-none">
            <TableHeader>
              <TableRow hover={false}>
                <TableHead>Voucher #</TableHead>
                <TableHead>Date</TableHead>
                <TableHead>Total Amount</TableHead>
                <TableHead>Status</TableHead>
                <TableHead align="right">Type</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {isLoading ? (
                <TableLoading colSpan={5} rows={4} />
              ) : vouchers.length === 0 ? (
                <TableEmpty
                  colSpan={5}
                  message="No distribution vouchers recorded yet in this organization."
                />
              ) : (
                vouchers.map((voucher) => {
                  const badge = getStatusBadgeConfig(voucher.status);
                  return (
                    <TableRow key={voucher.id}>
                      <TableCell className="font-medium font-mono text-xs text-slate-900">
                        {voucher.voucherNumber || `#${voucher.id}`}
                      </TableCell>
                      <TableCell className="text-xs text-slate-500">
                        {formatDate(voucher.voucherDate || voucher.createdAt)}
                      </TableCell>
                      <TableCell className="font-semibold text-xs text-slate-900">
                        {formatCurrency(voucher.totalAmount)}
                      </TableCell>
                      <TableCell>
                        <Badge variant={badge.variant} size="sm">
                          {badge.label}
                        </Badge>
                      </TableCell>
                      <TableCell align="right">
                        {voucher.reversalOfId ? (
                          <Badge variant="info" size="sm">
                            Reversal
                          </Badge>
                        ) : (
                          <span className="text-xs text-slate-400">Distribution</span>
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
          Endpoint: GET /api/v1/vouchers
        </div>
      </CardContent>
    </Card>
  );
}

export default RecentTransactions;
