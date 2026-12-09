"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { AlertTriangle, ArrowRight, CheckCircle2, Zap } from "lucide-react";
import { api, getAuthSession } from "@/lib/api";
import { Card, DataTable, PageHeader, type Column } from "@/components/SharedUI";
import type { ConflictItem } from "@/lib/types";

export default function DashboardPage() {
  const session = getAuthSession();
  const { data, isLoading, error } = useQuery({
    queryKey: ["dashboard", 2026, 12, session?.email],
    queryFn: () => api.getDashboard(2026, 12),
    enabled: !!session,
  });

  const conflictCols: Column<ConflictItem>[] = [
    {
      key: "severity",
      header: "Severity",
      render: (c) => (
        <span
          className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
            c.severity === "MANDATORY"
              ? "bg-gap text-on-gap"
              : "bg-warning text-on-warning"
          }`}
        >
          {c.severity}
        </span>
      ),
    },
    {
      key: "type",
      header: "Type",
      render: (c) => <span className="font-medium text-on-surface">{c.type}</span>,
    },
    {
      key: "date",
      header: "Date",
      render: (c) => <span className="tabular-nums">{c.date || "—"}</span>,
    },
    {
      key: "message",
      header: "Explanation",
      render: (c) => <span className="text-on-surface-muted">{c.message}</span>,
    },
  ];

  return (
    <div>
      <PageHeader
        title="Operations Dashboard"
        subtitle="December 2026 roster health, coverage metrics, and open conflicts."
        actions={
          <>
            <Link
              href="/generate"
              className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
            >
              <Zap className="w-4 h-4" />
              Generate Roster
            </Link>
            <Link
              href="/roster"
              className="inline-flex items-center gap-2 px-4 py-2 rounded-sm border border-border bg-surface text-[14px] font-medium hover:bg-surface-muted"
            >
              Open Roster Grid
              <ArrowRight className="w-4 h-4" />
            </Link>
          </>
        }
      />

      {error && (
        <Card className="p-4 mb-6 bg-gap/40 border-on-gap text-on-gap text-[14px]">
          Unable to connect to backend API. Ensure Spring Boot is running on{" "}
          <code>{process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080/api"}</code>.
        </Card>
      )}

      {isLoading ? (
        <div className="text-[14px] text-on-surface-muted">Loading dashboard...</div>
      ) : (
        <>
          <div data-tour="dashboard-kpis" className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
            <Card className="p-5">
              <div className="text-[12px] font-semibold uppercase tracking-wider text-on-surface-muted">
                Coverage Health
              </div>
              <div className="text-stat-value tabular-nums text-on-surface mt-2">
                {data?.roster ? `${data.coveragePercent}%` : "No Roster"}
              </div>
              <div className="text-[13px] text-on-surface-muted mt-1 tabular-nums">
                {data?.roster
                  ? `${data.coveredProcessDays} / ${data.totalOperatingProcessDays} process-days covered`
                  : "Generate Dec 2026 roster to inspect"}
              </div>
            </Card>

            <Card className="p-5">
              <div className="text-[12px] font-semibold uppercase tracking-wider text-on-surface-muted">
                Mandatory Conflicts
              </div>
              <div
                className={`text-stat-value tabular-nums mt-2 ${
                  (data?.mandatoryConflicts ?? 0) > 0 ? "text-on-gap" : "text-on-working"
                }`}
              >
                {data?.mandatoryConflicts ?? 0}
              </div>
              <div className="text-[13px] text-on-surface-muted mt-1">
                Blocks publish unless overridden
              </div>
            </Card>

            <Card className="p-5">
              <div className="text-[12px] font-semibold uppercase tracking-wider text-on-surface-muted">
                Preference Warnings
              </div>
              <div className="text-stat-value tabular-nums text-on-warning mt-2">
                {data?.preferenceWarnings ?? 0}
              </div>
              <div className="text-[13px] text-on-surface-muted mt-1">
                Preferred off & fairness notices
              </div>
            </Card>

            <Card className="p-5">
              <div className="text-[12px] font-semibold uppercase tracking-wider text-on-surface-muted">
                Active Workforce
              </div>
              <div className="text-stat-value tabular-nums text-on-surface mt-2">
                {data?.totalEmployees ?? 0}
              </div>
              <div className="text-[13px] text-on-surface-muted mt-1 tabular-nums">
                {data?.totalBrands ?? 0} brands • {data?.totalProcesses ?? 0} processes
              </div>
            </Card>
          </div>

          <div className="flex items-center justify-between mb-3">
            <h2 className="text-[16px] font-semibold text-on-surface flex items-center gap-2">
              {(data?.mandatoryConflicts ?? 0) > 0 ? (
                <AlertTriangle className="w-4 h-4 text-on-gap" />
              ) : (
                <CheckCircle2 className="w-4 h-4 text-on-working" />
              )}
              Top Open Conflicts
            </h2>
            <Link
              href="/conflicts"
              className="text-[13px] font-medium text-primary hover:underline"
            >
              View all conflicts →
            </Link>
          </div>

          <DataTable
            columns={conflictCols}
            data={data?.topConflicts ?? []}
            keyExtractor={(c) => `${c.type}-${c.date}-${c.processId}-${c.employeeId}`}
            emptyMessage={
              data?.roster
                ? "No open conflicts for December 2026."
                : "No roster generated yet. Click Generate Roster to run the scheduling engine."
            }
          />
        </>
      )}
    </div>
  );
}
