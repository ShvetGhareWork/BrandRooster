"use client";

import React, { useEffect, useMemo, useState } from "react";
import { api } from "@/lib/api";
import type {
  EditEntryPreview,
  EntryStatus,
  ProcessCoverageDay,
  RosterEntry,
} from "@/lib/types";

const STATUS_STYLE: Record<
  EntryStatus,
  { label: string; bg: string; text: string; extra?: string }
> = {
  WORKING: { label: "W", bg: "bg-working", text: "text-on-working" },
  WEEKLY_OFF: {
    label: "WO",
    bg: "bg-weekly-off",
    text: "text-on-weekly-off",
    extra: "stripe-wo",
  },
  HOLIDAY: {
    label: "PH",
    bg: "bg-holiday",
    text: "text-on-holiday",
    extra: "stripe-ph",
  },
  LEAVE: { label: "L", bg: "bg-leave", text: "text-on-leave" },
  COMP_OFF: { label: "CO", bg: "bg-comp-off", text: "text-on-comp-off" },
};

const ALL_STATUSES: { value: EntryStatus; label: string }[] = [
  { value: "WORKING", label: "W — Working" },
  { value: "WEEKLY_OFF", label: "WO — Weekly Off" },
  { value: "HOLIDAY", label: "PH — Public Holiday" },
  { value: "LEAVE", label: "L — Leave" },
  { value: "COMP_OFF", label: "CO — Comp-Off" },
];

interface RosterCellProps {
  entry: RosterEntry;
  isSunday: boolean;
  onSelect: (entry: RosterEntry) => void;
}

const RosterCell = React.memo(function RosterCell({
  entry,
  isSunday,
  onSelect,
}: RosterCellProps) {
  const style = STATUS_STYLE[entry.status];
  return (
    <td
      className={`p-1 border-r border-border-subtle text-center ${
        isSunday ? "bg-surface-sunday" : ""
      }`}
    >
      <button
        type="button"
        onClick={() => onSelect(entry)}
        title={`${entry.employeeName} • ${entry.date} • ${entry.status} (${entry.source})`}
        className={`w-full h-8 rounded-xs text-[12px] font-semibold tabular-nums flex items-center justify-center transition-opacity hover:opacity-85 ${
          style.bg
        } ${style.text} ${style.extra || ""} ${
          entry.source === "LOCKED"
            ? "ring-1 ring-inset ring-on-background/25"
            : entry.source === "MANUAL"
            ? "ring-1 ring-inset ring-primary"
            : ""
        }`}
      >
        {style.label}
      </button>
    </td>
  );
});

export function RosterGrid({
  rosterId,
  year,
  month,
  entries,
  coverage,
  onSaved,
}: {
  rosterId: number;
  year: number;
  month: number;
  entries: RosterEntry[];
  coverage: ProcessCoverageDay[];
  onSaved: () => void;
}) {
  const [selectedEntry, setSelectedEntry] = useState<RosterEntry | null>(null);
  const [proposedStatus, setProposedStatus] = useState<EntryStatus>("WORKING");
  const [reason, setReason] = useState("");
  const [preview, setPreview] = useState<EditEntryPreview | null>(null);
  const [previewLoading, setPreviewLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const daysInMonth = useMemo(() => new Date(year, month, 0).getDate(), [year, month]);

  const dayColumns = useMemo(() => {
    const cols: { dateStr: string; day: number; weekday: string; isSunday: boolean }[] = [];
    for (let d = 1; d <= daysInMonth; d++) {
      const dt = new Date(year, month - 1, d);
      const mm = String(month).padStart(2, "0");
      const dd = String(d).padStart(2, "0");
      cols.push({
        dateStr: `${year}-${mm}-${dd}`,
        day: d,
        weekday: dt.toLocaleDateString("en-US", { weekday: "short" }).slice(0, 2),
        isSunday: dt.getDay() === 0,
      });
    }
    return cols;
  }, [year, month, daysInMonth]);

  // Group entries by Pod -> Employee
  const groupedEmployees = useMemo(() => {
    const byEmp = new Map<
      number,
      {
        employeeId: number;
        employeeName: string;
        podName: string;
        byDate: Map<string, RosterEntry>;
      }
    >();

    for (const e of entries) {
      let empGroup = byEmp.get(e.employeeId);
      if (!empGroup) {
        empGroup = {
          employeeId: e.employeeId,
          employeeName: e.employeeName,
          podName: e.podName || "Unassigned",
          byDate: new Map(),
        };
        byEmp.set(e.employeeId, empGroup);
      }
      empGroup.byDate.set(e.date, e);
    }

    const byPod = new Map<string, typeof byEmp extends Map<number, infer V> ? V[] : never>();
    for (const emp of byEmp.values()) {
      const list = byPod.get(emp.podName) || [];
      list.push(emp);
      byPod.set(emp.podName, list);
    }
    return Array.from(byPod.entries());
  }, [entries]);

  // Aggregate daily coverage across filtered processes
  const coverageByDate = useMemo(() => {
    const map = new Map<string, { required: number; actual: number; hasGap: boolean }>();
    for (const c of coverage) {
      const prev = map.get(c.date) || { required: 0, actual: 0, hasGap: false };
      map.set(c.date, {
        required: prev.required + c.required,
        actual: prev.actual + c.actual,
        hasGap: prev.hasGap || c.hasGap,
      });
    }
    return map;
  }, [coverage]);

  const handleSelectCell = (entry: RosterEntry) => {
    setSelectedEntry(entry);
    setProposedStatus(entry.status);
    setReason("");
    setPreview(null);
    setError(null);
  };

  // Debounced live impact preview
  useEffect(() => {
    if (!selectedEntry) return;
    if (proposedStatus === selectedEntry.status) {
      setPreview(null);
      return;
    }
    const timer = setTimeout(async () => {
      setPreviewLoading(true);
      setError(null);
      try {
        const res = await api.previewEditEntry(rosterId, {
          employeeId: selectedEntry.employeeId,
          date: selectedEntry.date,
          status: proposedStatus,
          reason: reason || undefined,
        });
        setPreview(res);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Failed to preview edit");
      } finally {
        setPreviewLoading(false);
      }
    }, 250);
    return () => clearTimeout(timer);
  }, [selectedEntry, proposedStatus, reason, rosterId]);

  const handleSave = async () => {
    if (!selectedEntry) return;
    setSaving(true);
    setError(null);
    try {
      await api.editEntry(rosterId, {
        employeeId: selectedEntry.employeeId,
        date: selectedEntry.date,
        status: proposedStatus,
        reason: reason || "Manual grid edit",
      });
      setSelectedEntry(null);
      onSaved();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to save edit");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div data-tour="roster-grid" className="relative">
      <div className="bg-surface border border-border rounded-[8px] overflow-hidden">
        <div className="overflow-x-auto max-h-[68vh]">
          <table className="w-full border-collapse text-[14px]">
            <thead className="sticky top-0 z-20 bg-surface-muted border-b border-border">
              <tr>
                <th className="sticky left-0 z-30 bg-surface-muted px-4 py-2.5 text-left text-[12px] font-semibold uppercase tracking-wider text-on-surface-muted min-w-[200px] border-r border-border">
                  Employee
                </th>
                {dayColumns.map((col) => (
                  <th
                    key={col.dateStr}
                    className={`px-1 py-2 text-center min-w-[44px] border-r border-border-subtle ${
                      col.isSunday ? "bg-surface-sunday" : ""
                    }`}
                  >
                    <div className="text-[12px] font-semibold tabular-nums text-on-surface">
                      {col.day}
                    </div>
                    <div className="text-[10px] font-medium text-on-surface-muted">
                      {col.weekday}
                    </div>
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-border-subtle">
              {groupedEmployees.map(([podName, emps]) => (
                <React.Fragment key={podName}>
                  <tr className="bg-surface-muted/70">
                    <td
                      colSpan={dayColumns.length + 1}
                      className="sticky left-0 px-4 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-on-surface-muted border-b border-border-subtle"
                    >
                      {podName} ({emps.length})
                    </td>
                  </tr>
                  {emps.map((emp) => (
                    <tr key={emp.employeeId} className="hover:bg-surface-muted/40">
                      <td className="sticky left-0 z-10 bg-surface px-4 py-2 font-medium text-on-surface border-r border-border whitespace-nowrap">
                        {emp.employeeName}
                      </td>
                      {dayColumns.map((col) => {
                        const entry = emp.byDate.get(col.dateStr);
                        if (!entry) {
                          return (
                            <td
                              key={col.dateStr}
                              className={`p-1 border-r border-border-subtle text-center text-on-surface-muted ${
                                col.isSunday ? "bg-surface-sunday" : ""
                              }`}
                            >
                              —
                            </td>
                          );
                        }
                        return (
                          <RosterCell
                            key={col.dateStr}
                            entry={entry}
                            isSunday={col.isSunday}
                            onSelect={handleSelectCell}
                          />
                        );
                      })}
                    </tr>
                  ))}
                </React.Fragment>
              ))}
            </tbody>
            {coverage.length > 0 && (
              <tfoot className="sticky bottom-0 z-20 bg-surface-muted border-t-2 border-border">
                <tr>
                  <td className="sticky left-0 z-30 bg-surface-muted px-4 py-2.5 text-[12px] font-semibold uppercase tracking-wider text-on-surface border-r border-border">
                    Coverage (Act / Req)
                  </td>
                  {dayColumns.map((col) => {
                    const cov = coverageByDate.get(col.dateStr);
                    if (!cov || cov.required === 0) {
                      return (
                        <td
                          key={col.dateStr}
                          className={`px-1 py-2 text-center text-[11px] text-on-surface-muted tabular-nums border-r border-border-subtle ${
                            col.isSunday ? "bg-surface-sunday" : ""
                          }`}
                        >
                          0/0
                        </td>
                      );
                    }
                    return (
                      <td
                        key={col.dateStr}
                        className={`px-1 py-2 text-center text-[11px] font-semibold tabular-nums border-r border-border-subtle ${
                          cov.hasGap
                            ? "bg-gap text-on-gap border-2 border-on-gap"
                            : "bg-working/60 text-on-working"
                        }`}
                      >
                        {cov.actual}/{cov.required}
                      </td>
                    );
                  })}
                </tr>
              </tfoot>
            )}
          </table>
        </div>
      </div>

      {/* Manual Edit Modal / Popover with Live Impact Preview */}
      {selectedEntry && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
          <div className="w-full max-w-[520px] bg-surface border border-border rounded-[8px] p-5">
            <div className="flex items-start justify-between mb-4">
              <div>
                <h3 className="text-[16px] font-semibold text-on-surface">
                  Edit Cell — {selectedEntry.employeeName}
                </h3>
                <p className="text-[13px] text-on-surface-muted tabular-nums">
                  Date: {selectedEntry.date} • Current: {selectedEntry.status} (
                  {selectedEntry.source})
                </p>
              </div>
              <button
                onClick={() => setSelectedEntry(null)}
                className="text-[13px] text-on-surface-muted hover:text-on-surface"
              >
                Close
              </button>
            </div>

            <div className="space-y-3">
              <div>
                <label className="block text-[13px] font-medium mb-1">
                  New Status
                </label>
                <select
                  value={proposedStatus}
                  onChange={(e) => setProposedStatus(e.target.value as EntryStatus)}
                  className="w-full rounded-sm border border-border bg-surface px-3 py-2 text-[14px]"
                >
                  {ALL_STATUSES.map((s) => (
                    <option key={s.value} value={s.value}>
                      {s.label}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-[13px] font-medium mb-1">
                  Reason (optional)
                </label>
                <input
                  type="text"
                  value={reason}
                  onChange={(e) => setReason(e.target.value)}
                  placeholder="e.g., Swap shift or emergency leave"
                  className="w-full rounded-sm border border-border bg-surface px-3 py-2 text-[14px]"
                />
              </div>

              {previewLoading && (
                <div className="text-[13px] text-on-surface-muted py-2">
                  Checking live coverage impact...
                </div>
              )}

              {preview && (
                <div className="rounded-sm border border-border bg-surface-muted p-3 space-y-2">
                  <div className="text-[12px] font-semibold uppercase tracking-wider text-on-surface-muted">
                    Live Impact Preview
                  </div>
                  {preview.newConflicts.length === 0 ? (
                    <div className="text-[13px] text-on-working font-medium">
                      No new conflicts on {selectedEntry.date}.
                    </div>
                  ) : (
                    <div className="space-y-1.5">
                      {preview.newConflicts.map((c, idx) => (
                        <div
                          key={idx}
                          className={`p-2 rounded-xs text-[13px] ${
                            c.severity === "MANDATORY"
                              ? "bg-gap text-on-gap border border-on-gap"
                              : "bg-warning text-on-warning"
                          }`}
                        >
                          <span className="font-semibold">{c.type}:</span> {c.message}
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}

              {error && (
                <div className="p-2.5 rounded-sm bg-gap text-on-gap text-[13px]">
                  {error}
                </div>
              )}
            </div>

            <div className="flex justify-end gap-2 mt-5">
              <button
                type="button"
                onClick={() => setSelectedEntry(null)}
                className="px-4 py-2 rounded-sm border border-border text-[14px] font-medium hover:bg-surface-muted"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={saving || proposedStatus === selectedEntry.status}
                onClick={handleSave}
                className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-50"
              >
                {saving ? "Saving..." : "Save Manual Edit"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
