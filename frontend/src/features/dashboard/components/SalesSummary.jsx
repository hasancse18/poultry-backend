import React from 'react';
import { useRecentSales } from '../hooks/useDashboardData';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableCell, TableLoading, TableEmpty } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { formatCurrency, formatQuantity, formatDate, getStatusBadgeConfig } from '../../../utils/formatters';
import { TrendingUp, ArrowUpRight, AlertCircle, RefreshCw } from 'lucide-react';
import { Link } from 'react-router-dom';

export function SalesSummary() {
  const { data, isLoading, isError, error, refetch } = useRecentSales();

  const sales = data?.content || [];

  return (
    <Card className="h-full flex flex-col">
      <CardHeader className="p-5 flex flex-row items-center justify-between space-y-0">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-sky-50 text-sky-700">
            <TrendingUp className="h-4 w-4" />
          </div>
          <div>
            <CardTitle>Poultry Sales &amp; Harvesting</CardTitle>
            <p className="text-xs text-slate-500">Live bird lots, weights, and dealer/farmer credits</p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => refetch()}
            className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
            title="Refresh sales"
          >
            <RefreshCw className="h-3.5 w-3.5" />
          </button>
          <Link to="/sale-lots">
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
              {error?.message || 'Failed to load sales'}
            </p>
            <Button variant="outline" size="sm" onClick={() => refetch()}>
              Retry
            </Button>
          </div>
        ) : (
          <TableContainer className="border-none shadow-none rounded-none">
            <TableHeader>
              <TableRow hover={false}>
                <TableHead>Serial #</TableHead>
                <TableHead>Farmer / Batch</TableHead>
                <TableHead>Pieces / Weight</TableHead>
                <TableHead>Total Amount</TableHead>
                <TableHead>Buyer</TableHead>
                <TableHead align="right">Status</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {isLoading ? (
                <TableLoading colSpan={6} rows={4} />
              ) : sales.length === 0 ? (
                <TableEmpty
                  colSpan={6}
                  message="No poultry sales recorded yet in this organization."
                />
              ) : (
                sales.map((sale) => {
                  const badge = getStatusBadgeConfig(sale.status);
                  return (
                    <TableRow key={sale.id}>
                      <TableCell className="font-mono text-xs text-slate-900 font-medium">
                        {sale.serialNumber || `#${sale.id}`}
                      </TableCell>
                      <TableCell className="text-xs">
                        <span className="font-semibold text-slate-800 block">
                          {sale.farmerName || `Farmer #${sale.farmerId}`}
                        </span>
                        <span className="text-[11px] text-slate-400">
                          {sale.batchNumber ? `Batch ${sale.batchNumber}` : `Batch #${sale.batchId}`}
                        </span>
                      </TableCell>
                      <TableCell className="text-xs text-slate-600">
                        <span className="font-medium text-slate-900">
                          {formatQuantity(sale.pieces, 'pcs')}
                        </span>
                        <span className="block text-[11px] text-slate-400">
                          {formatQuantity(sale.weight, 'kg')}
                        </span>
                      </TableCell>
                      <TableCell className="font-bold text-xs text-slate-900">
                        {formatCurrency(sale.totalAmount)}
                      </TableCell>
                      <TableCell>
                        <Badge variant="default" size="sm">
                          {sale.buyerType}
                        </Badge>
                      </TableCell>
                      <TableCell align="right">
                        <Badge variant={badge.variant} size="sm">
                          {badge.label}
                        </Badge>
                      </TableCell>
                    </TableRow>
                  );
                })
              )}
            </TableBody>
          </TableContainer>
        )}

        <div className="p-3 bg-slate-50/60 border-t border-slate-100 text-[11px] text-slate-400 font-mono">
          Endpoint: GET /api/v1/sale-lots
        </div>
      </CardContent>
    </Card>
  );
}

export default SalesSummary;
