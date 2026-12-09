"use client";

import { useState } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Download, Send } from "lucide-react";
import { api } from "@/lib/api";
import { RosterGrid } from "@/components/RosterGrid";
import { Card, Modal, PageHeader } from "@/components/SharedUI";

type ViewTab = "COMPANY" | "POD" | "BRAND" | "PROCESS" | "EMPLOYEE";

export default function RosterPage() {
  const [tab, setTab] = useState<ViewTab>("COMPANY");
  const [podId, setPodId] = useState<number | undefined>();
  const [brandId, setBrandId] = useState<number | undefined>();
  const [processId, setProcessId] = useState<number | undefined>();
  const [employeeId, setEmployeeId] = useState<number | undefined>();

  const [publishOpen, setPublishOpen] = useState(false);
  const [overrideReason, setOverrideReason] = useState("");
  const [publishError, setPublishError] = useState<string | null>(null);

  const queryClient = useQueryClient();

  const { data: summary, isLoading: loadingSummary } = useQuery({
    queryKey: ["roster-period", 2026, 12],
    queryFn: () => api.getRosterByPeriod(2026, 12),
    retry: false,
  });

  const activeFilters = {
    pod: tab === "POD" ? podId : undefined,
    brand: tab === "BRAND" ? brandId : undefined,
    process: tab === "PROCESS" ? processId : undefined,
    employee: tab === "EMPLOYEE" ? employeeId : undefined,
  };

  const { data: detail, isLoading: loadingDetail } = useQuery({
    queryKey: ["roster", summary?.id, activeFilters],
    queryFn: () => api.getRosterDetail(summary!.id, activeFilters),
    enabled: !!summary?.id,
  });

  const { data: pods = [] } = useQuery({ queryKey: ["pods"], queryFn: api.listPods });
  const { data: brands = [] } = useQuery({ queryKey: ["brands"], queryFn: api.listBrands });
  const { data: processes = [] } = useQuery({ queryKey: ["processes"], queryFn: api.listProcesses });
  const { data: employees = [] } = useQuery({ queryKey: ["employees"], queryFn: api.listEmployees });

  const publishMutation = useMutation({
    mutationFn: () => api.publishRoster(summary!.id, overrideReason || undefined),
    onSuccess: () => {
      setPublishOpen(false);
      setOverrideReason("");
      setPublishError(null);
      queryClient.invalidateQueries({ queryKey: ["roster-period"] });
      queryClient.invalidateQueries({ queryKey: ["roster"] });
    },
    onError: (err) => {
      setPublishError(err instanceof Error ? err.message : "Failed to publish");
    },
  });

  const tabs: { key: ViewTab; label: string }[] = [
    { key: "COMPANY", label: "Company" },
    { key: "POD", label: "Pod" },
    { key: "BRAND", label: "Brand" },
    { key: "PROCESS", label: "Process" },
    { key: "EMPLOYEE", label: "Employee" },
  ];

  return (
    <div>
      <PageHeader
        title="Monthly Roster — Dec 2026"
        subtitle={
          summary
            ? `Status: ${summary.status} • ${summary.mandatoryConflictCount} mandatory conflict(s) • ${summary.preferenceWarningCount} preference warning(s)`
            : "Generate a roster first to view and edit schedules."
        }
        actions={
          summary && (
            <>
              <button
                type="button"
                onClick={() => api.downloadCsv(summary.id)}
                className="inline-flex items-center gap-2 px-3.5 py-2 rounded-sm border border-border bg-surface text-[14px] font-medium hover:bg-surface-muted"
              >
                <Download className="w-4 h-4" />
                Export CSV
              </button>
              <button
                type="button"
                onClick={() => {
                  setPublishError(null);
                  setPublishOpen(true);
                }}
                className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
              >
                <Send className="w-4 h-4" />
                {summary.status === "PUBLISHED" ? "Published" : "Publish Roster"}
              </button>
            </>
          )
        }
      />

      {!loadingSummary && !summary && (
        <Card className="p-8 text-center">
          <p className="text-[14px] text-on-surface-muted mb-4">
            No roster has been generated for December 2026 yet.
          </p>
          <Link
            href="/generate"
            className="inline-flex items-center px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
          >
            Go to Generate Roster
          </Link>
        </Card>
      )}

      {summary && (
        <>
          <div className="flex flex-wrap items-center justify-between gap-4 mb-4">
            <div className="inline-flex rounded-sm border border-border bg-surface p-1">
              {tabs.map((t) => (
                <button
                  key={t.key}
                  type="button"
                  onClick={() => setTab(t.key)}
                  className={`px-3.5 py-1.5 rounded-xs text-[13px] font-medium transition-colors ${
                    tab === t.key
                      ? "bg-primary text-on-primary"
                      : "text-on-surface-muted hover:text-on-surface"
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>

            <div className="flex items-center gap-3">
              {tab === "POD" && (
                <select
                  value={podId || ""}
                  onChange={(e) => setPodId(e.target.value ? Number(e.target.value) : undefined)}
                  className="rounded-sm border border-border bg-surface px-3 py-1.5 text-[13px]"
                >
                  <option value="">All Pods</option>
                  {pods.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name}
                    </option>
                  ))}
                </select>
              )}

              {tab === "BRAND" && (
                <select
                  value={brandId || ""}
                  onChange={(e) => setBrandId(e.target.value ? Number(e.target.value) : undefined)}
                  className="rounded-sm border border-border bg-surface px-3 py-1.5 text-[13px]"
                >
                  <option value="">All Brands</option>
                  {brands.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.name} ({b.calendarType})
                    </option>
                  ))}
                </select>
              )}

              {tab === "PROCESS" && (
                <select
                  value={processId || ""}
                  onChange={(e) =>
                    setProcessId(e.target.value ? Number(e.target.value) : undefined)
                  }
                  className="rounded-sm border border-border bg-surface px-3 py-1.5 text-[13px]"
                >
                  <option value="">All Processes</option>
                  {processes.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.brandName} — {p.name}
                    </option>
                  ))}
                </select>
              )}

              {tab === "EMPLOYEE" && (
                <select
                  value={employeeId || ""}
                  onChange={(e) =>
                    setEmployeeId(e.target.value ? Number(e.target.value) : undefined)
                  }
                  className="rounded-sm border border-border bg-surface px-3 py-1.5 text-[13px]"
                >
                  <option value="">All Employees</option>
                  {employees.map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.name}
                    </option>
                  ))}
                </select>
              )}
            </div>
          </div>

          {/* Legend */}
          <div className="flex flex-wrap items-center gap-3 mb-4 text-[12px]">
            <span className="px-2 py-0.5 rounded-xs bg-working text-on-working font-semibold">
              W = Working
            </span>
            <span className="px-2 py-0.5 rounded-xs bg-weekly-off text-on-weekly-off stripe-wo font-semibold">
              WO = Weekly Off
            </span>
            <span className="px-2 py-0.5 rounded-xs bg-holiday text-on-holiday stripe-ph font-semibold">
              PH = Public Holiday
            </span>
            <span className="px-2 py-0.5 rounded-xs bg-leave text-on-leave font-semibold">
              L = Leave
            </span>
            <span className="px-2 py-0.5 rounded-xs bg-comp-off text-on-comp-off font-semibold">
              CO = Comp-Off
            </span>
            <span className="px-2 py-0.5 rounded-xs bg-gap text-on-gap border border-on-gap font-semibold">
              Red = Coverage Gap
            </span>
          </div>

          {loadingDetail || !detail ? (
            <div className="text-[14px] text-on-surface-muted">Loading roster grid...</div>
          ) : (
            <RosterGrid
              rosterId={summary.id}
              year={summary.year}
              month={summary.month}
              entries={detail.entries}
              coverage={detail.coverage}
              onSaved={() => {
                queryClient.invalidateQueries({ queryKey: ["roster"] });
                queryClient.invalidateQueries({ queryKey: ["roster-period"] });
                queryClient.invalidateQueries({ queryKey: ["dashboard"] });
              }}
            />
          )}
        </>
      )}

      <Modal
        open={publishOpen}
        onClose={() => setPublishOpen(false)}
        title="Publish Monthly Roster"
      >
        <div className="space-y-4">
          {summary && summary.mandatoryConflictCount > 0 ? (
            <div className="p-3 rounded-sm bg-gap text-on-gap text-[13px]">
              There are currently <strong>{summary.mandatoryConflictCount}</strong> open
              mandatory conflict(s). Publishing requires an explicit manager override reason.
            </div>
          ) : (
            <p className="text-[14px] text-on-surface-muted">
              No mandatory conflicts remain. Ready to publish December 2026 roster.
            </p>
          )}

          {summary && summary.mandatoryConflictCount > 0 && (
            <div>
              <label className="block text-[13px] font-medium mb-1">
                Override Reason
              </label>
              <input
                type="text"
                value={overrideReason}
                onChange={(e) => setOverrideReason(e.target.value)}
                placeholder="Explain why you are publishing with open conflicts..."
                className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
              />
            </div>
          )}

          {publishError && (
            <div className="p-2.5 rounded-sm bg-gap text-on-gap text-[13px]">
              {publishError}
            </div>
          )}

          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setPublishOpen(false)}
              className="px-4 py-2 rounded-sm border border-border text-[14px] font-medium"
            >
              Cancel
            </button>
            <button
              type="button"
              disabled={publishMutation.isPending}
              onClick={() => publishMutation.mutate()}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
            >
              {publishMutation.isPending ? "Publishing..." : "Confirm Publish"}
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
