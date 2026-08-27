import React from 'react';
import { useDashboardSummary } from '../hooks/useDashboardData';
import { Card, CardContent } from '../../../components/common/Card';
import { Badge } from '../../../components/common/Badge';
import {
  Building2,
  Users,
  Package,
  Layers,
  TrendingUp,
  AlertCircle,
  HelpCircle,
} from 'lucide-react';

export function SummaryCards() {
  const { dealers, farmers, products, activeBatches } = useDashboardSummary();

  const cards = [
    {
      title: 'Active Batches',
      value: activeBatches.count,
      isLoading: activeBatches.isLoading,
      isError: activeBatches.isError,
      icon: Layers,
      iconBg: 'bg-brand-50 text-brand-600',
      tag: 'Live Flocks',
      tagVariant: 'success',
      endpoint: 'GET /api/v1/batches?status=ACTIVE',
    },
    {
      title: 'Registered Farmers',
      value: farmers.count,
      isLoading: farmers.isLoading,
      isError: farmers.isError,
      icon: Users,
      iconBg: 'bg-sky-50 text-sky-600',
      tag: 'Managed',
      tagVariant: 'info',
      endpoint: 'GET /api/v1/farmers',
    },
    {
      title: 'Dealers',
      value: dealers.count,
      isLoading: dealers.isLoading,
      isError: dealers.isError,
      icon: Building2,
      iconBg: 'bg-amber-50 text-amber-600',
      tag: 'Distribution',
      tagVariant: 'warning',
      endpoint: 'GET /api/v1/dealers',
    },
    {
      title: 'Products Catalog',
      value: products.count,
      isLoading: products.isLoading,
      isError: products.isError,
      icon: Package,
      iconBg: 'bg-purple-50 text-purple-600',
      tag: 'Feed & Meds',
      tagVariant: 'default',
      endpoint: 'GET /api/v1/products',
    },
  ];

  return (
    <div className="space-y-3">
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {cards.map((card, idx) => (
          <Card key={idx} hover className="relative overflow-hidden">
            <CardContent className="p-5">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                  {card.title}
                </p>
                <div
                  className={`flex h-10 w-10 items-center justify-center rounded-xl ${card.iconBg}`}
                >
                  <card.icon className="h-5 w-5" />
                </div>
              </div>

              <div className="mt-3">
                {card.isLoading ? (
                  <div className="h-8 w-16 bg-slate-200 animate-pulse rounded my-1" />
                ) : card.isError ? (
                  <div className="flex items-center gap-1 text-xs text-red-600 font-medium">
                    <AlertCircle className="h-3.5 w-3.5" />
                    <span>Unavailable</span>
                  </div>
                ) : (
                  <p className="text-2xl sm:text-3xl font-bold text-slate-900 tracking-tight">
                    {card.value !== null ? card.value : '0'}
                  </p>
                )}
              </div>

              <div className="mt-3 pt-2 border-t border-slate-100 flex items-center justify-between text-xs">
                <Badge variant={card.tagVariant} size="sm">
                  {card.tag}
                </Badge>
                <span className="text-[10px] text-slate-400 font-mono">
                  {card.endpoint.split(' ')[1]}
                </span>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* Notice regarding un-aggregated financial analytics metrics */}
      <div className="flex flex-wrap items-center justify-between gap-2 p-3 rounded-xl bg-slate-100/80 border border-slate-200 text-xs text-slate-600">
        <div className="flex items-center gap-2">
          <HelpCircle className="h-4 w-4 text-slate-400 shrink-0" />
          <span>
            <strong>Aggregated Metrics Notice:</strong> Daily revenue &amp; collections aggregations require a dedicated reporting endpoint on the backend.
          </span>
        </div>
        <span className="text-[11px] font-mono text-slate-500 bg-white px-2 py-0.5 rounded border border-slate-200">
          Backend Source of Truth Enforced
        </span>
      </div>
    </div>
  );
}

export default SummaryCards;
