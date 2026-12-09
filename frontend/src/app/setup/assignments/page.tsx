"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import { DataTable, Modal, PageHeader, type Column } from "@/components/SharedUI";
import type { Assignment } from "@/lib/types";

export default function AssignmentsPage() {
  const [open, setOpen] = useState(false);
  const [employeeId, setEmployeeId] = useState<number>(1);
  const [processId, setProcessId] = useState<number>(1);
  const [isBackup, setIsBackup] = useState(false);
  const queryClient = useQueryClient();

  const { data: assignments = [] } = useQuery({ queryKey: ["assignments"], queryFn: api.listAssignments });
  const { data: employees = [] } = useQuery({ queryKey: ["employees"], queryFn: api.listEmployees });
  const { data: processes = [] } = useQuery({ queryKey: ["processes"], queryFn: api.listProcesses });

  const createMutation = useMutation({
    mutationFn: () => api.createAssignment({ employeeId, processId, isBackup }),
    onSuccess: () => {
      setOpen(false);
      queryClient.invalidateQueries({ queryKey: ["assignments"] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: api.deleteAssignment,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["assignments"] }),
  });

  const columns: Column<Assignment>[] = [
    { key: "employee", header: "Employee", render: (a) => <span className="font-medium">{a.employeeName}</span> },
    { key: "brand", header: "Brand", render: (a) => a.brandName },
    { key: "process", header: "Process", render: (a) => a.processName },
    {
      key: "role",
      header: "Assignment Type",
      render: (a) => (
        <span
          className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
            a.isBackup
              ? "bg-comp-off text-on-comp-off"
              : "bg-working text-on-working"
          }`}
        >
          {a.isBackup ? "Backup" : "Primary"}
        </span>
      ),
    },
    {
      key: "actions",
      header: "",
      align: "right",
      render: (a) => (
        <button
          type="button"
          onClick={() => deleteMutation.mutate(a.id)}
          className="p-1.5 text-on-surface-muted hover:text-on-gap"
          aria-label="Delete assignment"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Process Assignments"
        subtitle="Map primary and backup employees to brand processes (supports multi-brand and multi-process)."
        actions={
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
          >
            <Plus className="w-4 h-4" />
            Add Assignment
          </button>
        }
      />
      <DataTable columns={columns} data={assignments} keyExtractor={(a) => a.id} />

      <Modal open={open} onClose={() => setOpen(false)} title="Assign Employee to Process">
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
          <div>
            <label className="block text-[13px] font-medium mb-1">Process</label>
            <select
              value={processId}
              onChange={(e) => setProcessId(Number(e.target.value))}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              {processes.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.brandName} — {p.name}
                </option>
              ))}
            </select>
          </div>
          <label className="flex items-center gap-2 text-[14px] pt-1">
            <input
              type="checkbox"
              checked={isBackup}
              onChange={(e) => setIsBackup(e.target.checked)}
            />
            <span>Mark as Backup (prioritized in Suggestion Engine)</span>
          </label>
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
              Save Assignment
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
