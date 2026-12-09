"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { AlertTriangle, CheckCircle2 } from "lucide-react";
import { api } from "@/lib/api";
import { Card, DataTable, PageHeader, type Column } from "@/components/SharedUI";
import type { ChangeLogItem, ChangePreview, EntryStatus } from "@/lib/types";

export default function ChangesPage() {
  const [employeeId, setEmployeeId] = useState<number>(7); // Default to AuraSkin sole employee for quick demo
  const [startDate, setStartDate] = useState("2026-12-16");
  const [endDate, setEndDate] = useState("2026-12-16");
  const [targetStatus, setTargetStatus] = useState<EntryStatus>("LEAVE");
  const [reason, setReason] = useState("Planned leave");
  const [coverEmployeeId, setCoverEmployeeId] = useState<number | null>(null);
  const [preview, setPreview] = useState<ChangePreview | null>(null);
  const [appliedMsg, setAppliedMsg] = useState<string | null>(null);

  const queryClient = useQueryClient();

  const { data: summary } = useQuery({
    queryKey: ["roster-period", 2026, 12],
    queryFn: () => api.getRosterByPeriod(2026, 12),
    retry: false,
  });

  const { data: employees = [] } = useQuery({
    queryKey: ["employees"],
    queryFn: api.listEmployees,
  });

  const { data: changeLogs = [] } = useQuery({
    queryKey: ["change-log", summary?.id],
    queryFn: () => api.getChangeLog(summary!.id),
    enabled: !!summary?.id,
  });

  const previewMutation = useMutation({
    mutationFn: () =>
      api.previewChange(summary!.id, {
        employeeId,
        startDate,
        endDate,
        targetStatus,
        reason,
        coverEmployeeId,
      }),
    onSuccess: (data) => {
      setPreview(data);
      setAppliedMsg(null);
    },
  });

  const applyMutation = useMutation({
    mutationFn: () =>
      api.applyChange(summary!.id, {
        employeeId,
        startDate,
        endDate,
        targetStatus,
        reason,
        coverEmployeeId,
      }),
    onSuccess: () => {
      setPreview(null);
      setAppliedMsg("Change applied to affected dates only and logged.");
      queryClient.invalidateQueries({ queryKey: ["change-log"] });
      queryClient.invalidateQueries({ queryKey: ["roster"] });
      queryClient.invalidateQueries({ queryKey: ["roster-period"] });
      queryClient.invalidateQueries({ queryKey: ["conflicts"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });

  const logCols: Column<ChangeLogItem>[] = [
    {
      key: "createdAt",
      header: "Timestamp",
      render: (l) => (
        <span className="tabular-nums text-[12px] text-on-surface-muted">
          {new Date(l.createdAt).toLocaleString()}
        </span>
      ),
    },
    { key: "who", header: "Who", render: (l) => l.who },
    { key: "what", header: "Change", render: (l) => <span className="font-medium">{l.what}</span> },
    {
      key: "transition",
      header: "Before → After",
      render: (l) => (
        <span className="tabular-nums text-[12px]">
          {l.before || "—"} → <strong>{l.after || "—"}</strong>
        </span>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Post-Generation Changes"
        subtitle="Preview coverage impact for new leave, comp-off, or weekly-off changes before applying to affected dates only."
      />

      <div data-tour="changes-preview" className="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-8">
        <Card className="p-5 space-y-4">
          <h2 className="text-[16px] font-semibold text-on-surface">
            Propose Schedule Change
          </h2>

          <div>
            <label className="block text-[13px] font-medium mb-1">Employee</label>
            <select
              value={employeeId}
              onChange={(e) => {
                setEmployeeId(Number(e.target.value));
                setCoverEmployeeId(null);
                setPreview(null);
              }}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              {employees.map((emp) => (
                <option key={emp.id} value={emp.id}>
                  {emp.name} ({emp.podName || "No Pod"})
                </option>
              ))}
            </select>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-[13px] font-medium mb-1">Start Date</label>
              <input
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                className="w-full rounded-sm border border-border px-3 py-2 text-[14px] tabular-nums"
              />
            </div>
            <div>
              <label className="block text-[13px] font-medium mb-1">End Date</label>
              <input
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
                className="w-full rounded-sm border border-border px-3 py-2 text-[14px] tabular-nums"
              />
            </div>
          </div>

          <div>
            <label className="block text-[13px] font-medium mb-1">Change Type</label>
            <select
              value={targetStatus}
              onChange={(e) => setTargetStatus(e.target.value as EntryStatus)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              <option value="LEAVE">Approved Leave (L)</option>
              <option value="COMP_OFF">Approved Comp-Off (CO)</option>
              <option value="WEEKLY_OFF">Weekly Off (WO)</option>
            </select>
          </div>

          <div>
            <label className="block text-[13px] font-medium mb-1">Reason</label>
            <input
              type="text"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>

          <div className="flex gap-3 pt-2">
            <button
              type="button"
              disabled={!summary || previewMutation.isPending}
              onClick={() => previewMutation.mutate()}
              className="px-4 py-2 rounded-sm border border-primary text-primary text-[14px] font-medium hover:bg-primary-soft disabled:opacity-50"
            >
              {previewMutation.isPending ? "Checking Impact..." : "Preview Impact"}
            </button>
            <button
              type="button"
              disabled={!summary || applyMutation.isPending}
              onClick={() => applyMutation.mutate()}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-50"
            >
              {applyMutation.isPending ? "Applying..." : "Apply Change"}
            </button>
          </div>

          {appliedMsg && (
            <div className="p-3 rounded-sm bg-working text-on-working text-[13px] flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              {appliedMsg}
            </div>
          )}
        </Card>

        <Card className="p-5">
          <h2 className="text-[16px] font-semibold text-on-surface mb-3">
            Impact Preview
          </h2>
          {!preview ? (
            <p className="text-[14px] text-on-surface-muted">
              Click <strong>Preview Impact</strong> to see which brands and processes would drop below required coverage and view suggested backup employees.
            </p>
          ) : !preview.hasGaps ? (
            <div className="p-4 rounded-sm bg-working text-on-working text-[14px] font-medium">
              Safe to apply: {preview.employeeName} can take {preview.targetStatus} from{" "}
              {preview.startDate} to {preview.endDate} with zero coverage gaps.
            </div>
          ) : (
            <div className="space-y-3">
              <div className="p-3 rounded-sm bg-gap text-on-gap text-[13px] font-medium flex items-center gap-2">
                <AlertTriangle className="w-4 h-4 shrink-0" />
                {preview.impacts.length} process-day gap(s) detected if applied without cover.
              </div>
              {preview.impacts.map((imp, idx) => (
                <div
                  key={idx}
                  className="p-3.5 rounded-sm border border-border bg-surface-muted space-y-2"
                >
                  <div className="flex items-center justify-between text-[14px] font-semibold">
                    <span>
                      {imp.brandName} — {imp.processName}
                    </span>
                    <span className="tabular-nums text-on-gap">
                      {imp.date}: {imp.afterActual}/{imp.required} staff
                    </span>
                  </div>
                  {imp.suggestedFixes.length > 0 && (
                    <div className="space-y-1.5 pt-1">
                      <div className="text-[11px] font-semibold uppercase tracking-wider text-on-surface-muted">
                        Select Backup / Cover Employee
                      </div>
                      {imp.suggestedFixes.map((fix) => (
                        <label
                          key={fix.employeeId}
                          className="flex items-center justify-between p-2 rounded-xs border border-border bg-surface cursor-pointer text-[13px]"
                        >
                          <span className="flex items-center gap-2">
                            <input
                              type="radio"
                              name="coverEmployee"
                              checked={coverEmployeeId === fix.employeeId}
                              onChange={() => setCoverEmployeeId(fix.employeeId)}
                            />
                            <span className="font-medium">{fix.employeeName}</span>
                          </span>
                          <span className="text-[12px] text-on-surface-muted">
                            {fix.reason}
                          </span>
                        </label>
                      ))}
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      <h2 className="text-[16px] font-semibold text-on-surface mb-3">
        Change Log
      </h2>
      <DataTable
        columns={logCols}
        data={changeLogs}
        keyExtractor={(l) => l.id}
        emptyMessage="No manual edits or post-generation changes recorded yet."
      />
    </div>
  );
}
