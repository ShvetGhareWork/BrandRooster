"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "@/lib/api";
import { DataTable, PageHeader, SidePanel, type Column } from "@/components/SharedUI";
import type { ConflictItem } from "@/lib/types";

export default function ConflictsPage() {
  const [filter, setFilter] = useState<"ALL" | "MANDATORY" | "PREFERENCE">("ALL");
  const [selected, setSelected] = useState<ConflictItem | null>(null);
  const queryClient = useQueryClient();

  const { data: summary } = useQuery({
    queryKey: ["roster-period", 2026, 12],
    queryFn: () => api.getRosterByPeriod(2026, 12),
    retry: false,
  });

  const { data: conflicts = [], isLoading } = useQuery({
    queryKey: ["conflicts", summary?.id],
    queryFn: () => api.getConflicts(summary!.id),
    enabled: !!summary?.id,
  });

  const applyCoverMutation = useMutation({
    mutationFn: ({ employeeId, date }: { employeeId: number; date: string }) =>
      api.editEntry(summary!.id, {
        employeeId,
        date,
        status: "WORKING",
        reason: "Applied suggested fix from Conflicts panel",
      }),
    onSuccess: () => {
      setSelected(null);
      queryClient.invalidateQueries({ queryKey: ["conflicts"] });
      queryClient.invalidateQueries({ queryKey: ["roster"] });
      queryClient.invalidateQueries({ queryKey: ["roster-period"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });

  const filtered = conflicts.filter((c) => filter === "ALL" || c.severity === filter);

  const columns: Column<ConflictItem>[] = [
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
      header: "Conflict Type",
      render: (c) => <span className="font-medium">{c.type}</span>,
    },
    {
      key: "brand",
      header: "Brand / Process",
      render: (c) =>
        c.brandName ? `${c.brandName} (${c.processName || ""})` : c.employeeName || "—",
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
    {
      key: "action",
      header: "Fix",
      align: "right",
      render: (c) => (
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            setSelected(c);
          }}
          className="px-3 py-1 rounded-xs border border-border bg-surface text-[12px] font-medium hover:bg-surface-muted"
        >
          Suggest Fix ({c.suggestedFixes?.length || 0})
        </button>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Conflicts & Warnings"
        subtitle="Inspect mandatory coverage gaps and preference warnings, and apply suggested cover."
      />

      <div className="flex gap-2 mb-4">
        {(["ALL", "MANDATORY", "PREFERENCE"] as const).map((f) => (
          <button
            key={f}
            type="button"
            onClick={() => setFilter(f)}
            className={`px-3.5 py-1.5 rounded-sm text-[13px] font-medium border ${
              filter === f
                ? "bg-primary text-on-primary border-primary"
                : "bg-surface border-border text-on-surface-muted hover:text-on-surface"
            }`}
          >
            {f}
          </button>
        ))}
      </div>

      {isLoading ? (
        <div className="text-[14px] text-on-surface-muted">Loading conflicts...</div>
      ) : (
        <div data-tour="conflicts-table">
        <DataTable
          columns={columns}
          data={filtered}
          keyExtractor={(c, ) => `${c.id ?? c.type}-${c.date}-${c.processId}-${c.employeeId}`}
          onRowClick={(c) => setSelected(c)}
          emptyMessage="No conflicts match this filter."
        />
        </div>
      )}

      <SidePanel
        open={!!selected}
        onClose={() => setSelected(null)}
        title={selected?.type || "Conflict Detail"}
        subtitle={
          selected?.date
            ? `${selected.severity} • ${selected.date}`
            : selected?.severity
        }
      >
        {selected && (
          <div className="space-y-5">
            <div className="p-3.5 rounded-sm bg-surface-muted border border-border text-[14px]">
              {selected.message}
            </div>

            <div>
              <h3 className="text-[13px] font-semibold uppercase tracking-wider text-on-surface-muted mb-2.5">
                Suggested Fixes
              </h3>
              {!selected.suggestedFixes || selected.suggestedFixes.length === 0 ? (
                <p className="text-[13px] text-on-surface-muted">
                  No automated cover candidates found for this conflict. Edit the grid manually or adjust assignments.
                </p>
              ) : (
                <div className="space-y-2.5">
                  {selected.suggestedFixes.map((fix) => (
                    <div
                      key={fix.employeeId}
                      className="p-3.5 rounded-sm border border-border bg-surface flex items-center justify-between gap-3"
                    >
                      <div>
                        <div className="font-semibold text-[14px] text-on-surface">
                          {fix.employeeName}
                        </div>
                        <div className="text-[12px] text-on-surface-muted mt-0.5">
                          {fix.reason}
                        </div>
                      </div>
                      {selected.date && (
                        <button
                          type="button"
                          disabled={applyCoverMutation.isPending}
                          onClick={() =>
                            applyCoverMutation.mutate({
                              employeeId: fix.employeeId,
                              date: selected.date!,
                            })
                          }
                          className="shrink-0 px-3 py-1.5 rounded-sm bg-primary text-on-primary text-[12px] font-medium hover:bg-primary-hover"
                        >
                          Assign Cover
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </SidePanel>
    </div>
  );
}
