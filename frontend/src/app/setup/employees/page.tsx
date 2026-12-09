"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import { DataTable, Modal, PageHeader, type Column } from "@/components/SharedUI";
import type { Employee } from "@/lib/types";

export default function EmployeesPage() {
  const [open, setOpen] = useState(false);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [podId, setPodId] = useState<string>("");
  const [role, setRole] = useState("Operations Specialist");
  const queryClient = useQueryClient();

  const { data: employees = [] } = useQuery({ queryKey: ["employees"], queryFn: api.listEmployees });
  const { data: pods = [] } = useQuery({ queryKey: ["pods"], queryFn: api.listPods });

  const createMutation = useMutation({
    mutationFn: () =>
      api.createEmployee({
        name,
        email,
        podId: podId ? Number(podId) : null,
        role,
        active: true,
      }),
    onSuccess: () => {
      setOpen(false);
      setName("");
      setEmail("");
      queryClient.invalidateQueries({ queryKey: ["employees"] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: api.deleteEmployee,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["employees"] }),
  });

  const columns: Column<Employee>[] = [
    { key: "name", header: "Name", render: (e) => <span className="font-medium">{e.name}</span> },
    { key: "email", header: "Email", render: (e) => <span className="text-on-surface-muted">{e.email}</span> },
    { key: "pod", header: "Pod", render: (e) => e.podName || "Unassigned" },
    { key: "role", header: "Role", render: (e) => e.role },
    {
      key: "active",
      header: "Status",
      render: (e) => (
        <span
          className={`px-2 py-0.5 rounded-full text-[11px] font-semibold ${
            e.active ? "bg-working text-on-working" : "bg-weekly-off text-on-weekly-off"
          }`}
        >
          {e.active ? "Active" : "Inactive"}
        </span>
      ),
    },
    {
      key: "actions",
      header: "",
      align: "right",
      render: (e) => (
        <button
          type="button"
          onClick={() => deleteMutation.mutate(e.id)}
          className="p-1.5 text-on-surface-muted hover:text-on-gap"
          aria-label="Delete employee"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Employees"
        subtitle="Manage operations specialists, senior specialists, and pod leads."
        actions={
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
          >
            <Plus className="w-4 h-4" />
            Add Employee
          </button>
        }
      />
      <DataTable columns={columns} data={employees} keyExtractor={(e) => e.id} />

      <Modal open={open} onClose={() => setOpen(false)} title="Add Employee">
        <div className="space-y-3">
          <div>
            <label className="block text-[13px] font-medium mb-1">Full Name</label>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Email</label>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Pod</label>
            <select
              value={podId}
              onChange={(e) => setPodId(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              <option value="">Unassigned</option>
              {pods.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Role</label>
            <input
              value={role}
              onChange={(e) => setRole(e.target.value)}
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
              disabled={!name || !email || createMutation.isPending}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-50"
            >
              Save Employee
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
