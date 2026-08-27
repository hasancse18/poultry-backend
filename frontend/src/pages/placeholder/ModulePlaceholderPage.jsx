import React from 'react';
import { Card, CardHeader, CardTitle, CardContent } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input } from '../../components/common/Input';
import { Badge } from '../../components/common/Badge';
import { TableContainer, TableHeader, TableRow, TableHead, TableBody, TableEmpty } from '../../components/common/Table';
import { Plus, Search, Filter, Info } from 'lucide-react';

export function ModulePlaceholderPage({
  title,
  subtitle,
  endpoint,
  moduleKey,
}) {
  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold text-slate-900 tracking-tight">{title}</h1>
            <Badge variant="info" size="sm">Phase 1 Target</Badge>
          </div>
          <p className="mt-1 text-sm text-slate-500">{subtitle}</p>
        </div>

        <div className="flex items-center gap-2">
          <Button variant="primary" size="md" leftIcon={Plus}>
            New {title.replace(/s$/, '')}
          </Button>
        </div>
      </div>

      {/* Backend API Info Box */}
      <div className="flex items-start gap-3 p-4 rounded-xl bg-slate-900 text-slate-200 text-xs">
        <Info className="h-4 w-4 text-brand-400 shrink-0 mt-0.5" />
        <div>
          <span className="font-semibold text-white">Backend Contract Bound: </span>
          <code className="font-mono bg-slate-800 px-1.5 py-0.5 rounded text-brand-300">
            {endpoint}
          </code>
          <p className="mt-1 text-slate-400">
            Architecture layer is wired. UI components, pagination, and forms are ready to connect to Spring Boot REST endpoints in Phase 1.
          </p>
        </div>
      </div>

      {/* Reusable Data Table Shell */}
      <Card>
        <CardHeader className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="relative w-full sm:w-72">
            <Input
              placeholder={`Search ${title.toLowerCase()}...`}
              leftIcon={Search}
              className="h-9 text-xs"
            />
          </div>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm" leftIcon={Filter}>
              Filters
            </Button>
          </div>
        </CardHeader>

        <CardContent className="p-0">
          <TableContainer className="border-none shadow-none rounded-none">
            <TableHeader>
              <TableRow hover={false}>
                <TableHead>Reference / ID</TableHead>
                <TableHead>Details</TableHead>
                <TableHead>Status</TableHead>
                <TableHead>Created Date</TableHead>
                <TableHead align="right">Actions</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              <TableEmpty
                colSpan={5}
                message={`No ${title.toLowerCase()} loaded yet. Ready for Phase 1 data integration.`}
              />
            </TableBody>
          </TableContainer>
        </CardContent>
      </Card>
    </div>
  );
}

export default ModulePlaceholderPage;
