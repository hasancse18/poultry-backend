import React from 'react';
import { useInventorySummary } from '../hooks/useDashboardData';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableCell, TableLoading, TableEmpty } from '../../../components/common/Table';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { formatQuantity, formatDate } from '../../../utils/formatters';
import { Boxes, ArrowUpRight, AlertCircle, RefreshCw, Layers } from 'lucide-react';
import { Link } from 'react-router-dom';

export function InventorySummary() {
  const { stock, movements } = useInventorySummary();

  const stockItems = stock.data?.content || [];
  const movementItems = movements.data?.content || [];

  return (
    <Card className="h-full flex flex-col">
      <CardHeader className="p-5 flex flex-row items-center justify-between space-y-0">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-purple-50 text-purple-700">
            <Boxes className="h-4 w-4" />
          </div>
          <div>
            <CardTitle>Inventory &amp; Stock Points</CardTitle>
            <p className="text-xs text-slate-500">
              Live balances by Stock Point (Company / Dealer)
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            onClick={() => {
              stock.refetch();
              movements.refetch();
            }}
            className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
            title="Refresh inventory"
          >
            <RefreshCw className="h-3.5 w-3.5" />
          </button>
          <Link to="/inventory">
            <Button variant="ghost" size="sm" className="text-xs gap-1 text-brand-600">
              Manage <ArrowUpRight className="h-3.5 w-3.5" />
            </Button>
          </Link>
        </div>
      </CardHeader>

      <CardContent className="p-0 flex-1 flex flex-col justify-between">
        {stock.isError ? (
          <div className="p-6 text-center space-y-2">
            <AlertCircle className="h-6 w-6 text-red-500 mx-auto" />
            <p className="text-xs font-medium text-red-600">
              {stock.error?.message || 'Failed to load inventory'}
            </p>
            <Button variant="outline" size="sm" onClick={() => stock.refetch()}>
              Retry
            </Button>
          </div>
        ) : (
          <TableContainer className="border-none shadow-none rounded-none">
            <TableHeader>
              <TableRow hover={false}>
                <TableHead>Product ID</TableHead>
                <TableHead>Stock Point</TableHead>
                <TableHead>Ownership</TableHead>
                <TableHead align="right">Current Quantity</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {stock.isLoading ? (
                <TableLoading colSpan={4} rows={4} />
              ) : stockItems.length === 0 ? (
                <TableEmpty
                  colSpan={4}
                  message="No inventory records posted yet in this organization."
                />
              ) : (
                stockItems.map((item) => (
                  <TableRow key={item.id}>
                    <TableCell className="font-mono text-xs text-slate-900 font-medium">
                      Product #{item.productId}
                    </TableCell>
                    <TableCell>
                      <Badge
                        variant={item.stockPoint === 'COMPANY' ? 'brand' : 'warning'}
                        size="sm"
                      >
                        {item.stockPoint}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-xs text-slate-500">
                      {item.dealerId ? `Dealer #${item.dealerId}` : 'Central Warehouse'}
                    </TableCell>
                    <TableCell align="right" className="font-bold text-xs text-slate-900">
                      {formatQuantity(item.quantity)}
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </TableContainer>
        )}

        {/* Recent Stock Movements Stream */}
        {movementItems.length > 0 && (
          <div className="p-3.5 bg-slate-50/70 border-t border-slate-100 space-y-2">
            <div className="flex items-center justify-between text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <span>Recent Stock Movements</span>
              <span className="font-mono text-[10px] text-slate-400">
                GET /api/v1/inventory/transactions
              </span>
            </div>
            <div className="space-y-1.5">
              {movementItems.slice(0, 3).map((tx) => (
                <div
                  key={tx.id}
                  className="flex items-center justify-between text-xs p-2 rounded-lg bg-white border border-slate-200/60 shadow-xs"
                >
                  <div className="flex items-center gap-2">
                    <Badge variant="default" size="sm" className="font-mono text-[10px]">
                      {tx.type}
                    </Badge>
                    <span className="text-slate-600 font-medium truncate max-w-[120px] sm:max-w-[180px]">
                      {tx.remarks || `Product #${tx.productId}`}
                    </span>
                  </div>
                  <div className="text-right">
                    <span className="font-semibold text-slate-900">
                      Qty: {formatQuantity(tx.quantity)}
                    </span>
                    <span className="block text-[10px] text-slate-400">
                      {formatDate(tx.transactionDate || tx.createdAt)}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}

export default InventorySummary;
