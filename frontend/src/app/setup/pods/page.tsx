"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import { DataTable, Modal, PageHeader, type Column } from "@/components/SharedUI";
import type { Pod } from "@/lib/types";

export default function PodsPage() {
  const [open, setOpen] = useState(false);
  const [name, setName] = useState("");
  const [leadEmployeeId, setLeadEmployeeId] = useState<string>("");
  const queryClient = useQueryClient();

  const { data: pods = [] } = useQuery({ queryKey: ["pods"], queryFn: api.listPods });
  const { data: employees = [] } = useQuery({ queryKey: ["employees"], queryFn: api.listEmployees });

  const createMutation = useMutation({
    mutationFn: () =>
      api.createPod({
        name,
        leadEmployeeId: leadEmployeeId ? Number(leadEmployeeId) : null,
      }),
    onSuccess: () => {
      setOpen(false);
      setName("");
      queryClient.invalidateQueries({ queryKey: ["pods"] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: api.deletePod,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["pods"] }),
  });

  const columns: Column<Pod>[] = [
    { key: "name", header: "Pod Name", render: (p) => <span className="font-medium">{p.name}</span> },
    { key: "lead", header: "Pod Lead", render: (p) => p.leadEmployeeName || "Unassigned" },
    {
      key: "actions",
      header: "",
      align: "right",
      render: (p) => (
        <button
          type="button"
          onClick={() => deleteMutation.mutate(p.id)}
          className="p-1.5 text-on-surface-muted hover:text-on-gap"
          aria-label="Delete pod"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Pods"
        subtitle="Organize operations teams into pods with designated pod leads."
        actions={
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
          >
            <Plus className="w-4 h-4" />
            Add Pod
          </button>
        }
      />
      <DataTable columns={columns} data={pods} keyExtractor={(p) => p.id} />

      <Modal open={open} onClose={() => setOpen(false)} title="Add Pod">
        <div className="space-y-3">
          <div>
            <label className="block text-[13px] font-medium mb-1">Pod Name</label>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Pod Lead</label>
            <select
              value={leadEmployeeId}
              onChange={(e) => setLeadEmployeeId(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              <option value="">None</option>
              {employees.map((e) => (
                <option key={e.id} value={e.id}>
                  {e.name}
                </option>
              ))}
            </select>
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
              disabled={!name || createMutation.isPending}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-50"
            >
              Save Pod
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
