"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import { DataTable, Modal, PageHeader, type Column } from "@/components/SharedUI";
import type { TimeOff, WeeklyOffRule } from "@/lib/types";

export default function AvailabilityPage() {
  const [open, setOpen] = useState(false);
  const [employeeId, setEmployeeId] = useState<number>(1);
  const [startDate, setStartDate] = useState("2026-12-16");
  const [endDate, setEndDate] = useState("2026-12-16");
  const [type, setType] = useState<"LEAVE" | "COMP_OFF">("LEAVE");
  const [status, setStatus] = useState<"PENDING" | "APPROVED">("APPROVED");
  const [reason, setReason] = useState("");
  const queryClient = useQueryClient();

  const { data: timeOffs = [] } = useQuery({ queryKey: ["time-off"], queryFn: api.listTimeOffs });
  const { data: offRules = [] } = useQuery({ queryKey: ["weekly-off-rules"], queryFn: api.listWeeklyOffRules });
  const { data: employees = [] } = useQuery({ queryKey: ["employees"], queryFn: api.listEmployees });

  const createMutation = useMutation({
    mutationFn: () =>
      api.createTimeOff({ employeeId, startDate, endDate, type, status, reason }),
    onSuccess: () => {
      setOpen(false);
      setReason("");
      queryClient.invalidateQueries({ queryKey: ["time-off"] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: api.deleteTimeOff,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["time-off"] }),
  });

  const timeOffCols: Column<TimeOff>[] = [
    { key: "employee", header: "Employee", render: (t) => <span className="font-medium">{t.employeeName}</span> },
    { key: "dates", header: "Dates", render: (t) => <span className="tabular-nums">{t.startDate} → {t.endDate}</span> },
    {
      key: "type",
      header: "Type",
      render: (t) => (
        <span
          className={`px-2 py-0.5 rounded-xs text-[11px] font-semibold ${
            t.type === "LEAVE" ? "bg-leave text-on-leave" : "bg-comp-off text-on-comp-off"
          }`}
        >
          {t.type}
        </span>
      ),
    },
    { key: "status", header: "Status", render: (t) => t.status },
    { key: "reason", header: "Reason", render: (t) => <span className="text-on-surface-muted">{t.reason || "—"}</span> },
    {
      key: "actions",
      header: "",
      align: "right",
      render: (t) => (
        <button
          type="button"
          onClick={() => deleteMutation.mutate(t.id)}
          className="p-1.5 text-on-surface-muted hover:text-on-gap"
          aria-label="Delete time off"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      ),
    },
  ];

  const ruleCols: Column<WeeklyOffRule>[] = [
    { key: "employee", header: "Employee", render: (r) => <span className="font-medium">{r.employeeName}</span> },
    { key: "offs", header: "Offs / Week", align: "right", render: (r) => r.offsPerWeek },
    { key: "preferred", header: "Preferred Days", render: (r) => r.preferredDays.join(", ") || "None" },
    { key: "mandatory", header: "Mandatory", render: (r) => (r.isMandatory ? "Yes" : "No") },
  ];

  return (
    <div className="space-y-8">
      <div>
        <PageHeader
          title="Availability & Time Off"
          subtitle="Manage approved leaves, comp-offs, and weekly off rules."
          actions={
            <button
              type="button"
              onClick={() => setOpen(true)}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
            >
              <Plus className="w-4 h-4" />
              Add Leave / Comp-Off
            </button>
          }
        />
        <DataTable columns={timeOffCols} data={timeOffs} keyExtractor={(t) => t.id} />
      </div>

      <div>
        <h2 className="text-[16px] font-semibold text-on-surface mb-3">
          Weekly Off Rules
        </h2>
        <DataTable columns={ruleCols} data={offRules} keyExtractor={(r) => r.id} />
      </div>

      <Modal open={open} onClose={() => setOpen(false)} title="Add Leave or Comp-Off">
        <div className="space-y-3">
          <div>
            <label className="block text-[13px] font-medium mb-1">Employee</label>
            <select
              value={employeeId}
              onChange={(e) => setEmployeeId(Number(e.target.value))}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              {employees.map((e) => (
                <option key={e.id} value={e.id}>
                  {e.name}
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
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-[13px] font-medium mb-1">Type</label>
              <select
                value={type}
                onChange={(e) => setType(e.target.value as "LEAVE" | "COMP_OFF")}
                className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
              >
                <option value="LEAVE">LEAVE</option>
                <option value="COMP_OFF">COMP_OFF</option>
              </select>
            </div>
            <div>
              <label className="block text-[13px] font-medium mb-1">Status</label>
              <select
                value={status}
                onChange={(e) => setStatus(e.target.value as "PENDING" | "APPROVED")}
                className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
              >
                <option value="APPROVED">APPROVED</option>
                <option value="PENDING">PENDING</option>
              </select>
            </div>
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Reason</label>
            <input
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>
          <div className="flex justify-end gap-2 pt-3">
            <button
              type="button"
              onClick={() => setOpen(false)}
              className="px-4 py-2 rounded-sm border border-border text-[14px]"
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={() => createMutation.mutate()}
              disabled={createMutation.isPending}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
            >
              Save Time Off
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
