import React, { useState, useEffect } from 'react';
import { useFarmerOutstanding, useFarmerList } from '../hooks/useDashboardData';
import { useAuth } from '../../auth/hooks/useAuth';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Badge } from '../../../components/common/Badge';
import { Button } from '../../../components/common/Button';
import { formatCurrency } from '../../../utils/formatters';
import { Landmark, ArrowUpRight, AlertCircle, RefreshCw, Scale } from 'lucide-react';
import { Link } from 'react-router-dom';

export function OutstandingSummary() {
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

  const { data, isLoading, isError, error, refetch } = useFarmerOutstanding(selectedFarmerId);

  const selectedFarmer = farmers.find((f) => String(f.id) === String(selectedFarmerId));

  return (
    <Card className="h-full flex flex-col justify-between">
      <CardHeader className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3 space-y-0">
        <div className="flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-amber-50 text-amber-700">
            <Landmark className="h-4 w-4" />
          </div>
          <div>
            <CardTitle>Authoritative Ledger Outstanding</CardTitle>
            <p className="text-xs text-slate-500">Live running balance from PostgreSQL ledger engine</p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          {/* Farmer selector */}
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
            title="Refresh outstanding balance"
          >
            <RefreshCw className="h-3.5 w-3.5" />
          </button>
        </div>
      </CardHeader>

      <CardContent className="p-5 space-y-4">
        {isError ? (
          <div className="p-6 text-center space-y-2">
            <AlertCircle className="h-6 w-6 text-red-500 mx-auto" />
            <p className="text-xs font-medium text-red-600">
              {error?.message || 'Failed to load outstanding balance'}
            </p>
            <Button variant="outline" size="sm" onClick={() => refetch()}>
              Retry
            </Button>
          </div>
        ) : !selectedFarmerId ? (
          <div className="p-6 text-center text-xs text-slate-400">
            No farmer records available to calculate outstanding balance.
          </div>
        ) : (
          <div className="rounded-xl bg-gradient-to-br from-slate-900 to-slate-800 text-white p-5 space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-300">
                {selectedFarmer ? selectedFarmer.name : `Farmer #${selectedFarmerId}`}
              </span>
              <Badge variant="warning" size="sm">
                Ledger Recomputed
              </Badge>
            </div>

            <div>
              <p className="text-xs text-slate-400">Total Outstanding Balance</p>
              {isLoading ? (
                <div className="h-8 w-32 bg-slate-700 animate-pulse rounded my-1" />
              ) : (
                <p className="text-3xl font-extrabold text-amber-400 tracking-tight">
                  {formatCurrency(data?.outstandingAmount ?? 0)}
                </p>
              )}
            </div>

            <div className="pt-2 border-t border-slate-700/60 flex items-center justify-between text-xs text-slate-400">
              <span className="flex items-center gap-1">
                <Scale className="h-3.5 w-3.5 text-brand-400" /> DEBIT − CREDIT Formula
              </span>
              <Link
                to={`/farmers`}
                className="text-brand-300 hover:text-brand-200 flex items-center gap-1 font-medium"
              >
                Statement <ArrowUpRight className="h-3 w-3" />
              </Link>
            </div>
          </div>
        )}

        <div className="p-3 rounded-lg bg-slate-50 border border-slate-200/80 text-[11px] text-slate-600 space-y-1">
          <p className="font-semibold text-slate-800">Financial Integrity Rules:</p>
          <p className="text-slate-500">
            Outstanding is never stored as a mutable field. It is recalculated directly from ledger entries by Spring Boot.
          </p>
        </div>
      </CardContent>

      <div className="p-3 bg-slate-50/60 border-t border-slate-100 text-[11px] text-slate-400 font-mono">
        Endpoint: GET /api/v1/farmers/{'{farmerId}'}/outstanding
      </div>
    </Card>
  );
}

export default OutstandingSummary;
