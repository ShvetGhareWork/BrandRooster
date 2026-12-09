"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import { DataTable, Modal, PageHeader, type Column } from "@/components/SharedUI";
import type { ProcessItem } from "@/lib/types";

export default function ProcessesPage() {
  const [open, setOpen] = useState(false);
  const [brandId, setBrandId] = useState<number>(1);
  const [name, setName] = useState("CS");
  const [calendarType, setCalendarType] = useState<string>("");
  const [defaultMinStaff, setDefaultMinStaff] = useState(1);
  const queryClient = useQueryClient();

  const { data: processes = [] } = useQuery({ queryKey: ["processes"], queryFn: api.listProcesses });
  const { data: brands = [] } = useQuery({ queryKey: ["brands"], queryFn: api.listBrands });

  const createMutation = useMutation({
    mutationFn: () =>
      api.createProcess({
        brandId,
        name,
        calendarType: calendarType || null,
        defaultMinStaff,
      }),
    onSuccess: () => {
      setOpen(false);
      queryClient.invalidateQueries({ queryKey: ["processes"] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: api.deleteProcess,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["processes"] }),
  });

  const columns: Column<ProcessItem>[] = [
    { key: "brand", header: "Brand", render: (p) => <span className="font-medium">{p.brandName}</span> },
    { key: "name", header: "Process", render: (p) => p.name },
    {
      key: "calendar",
      header: "Effective Calendar",
      render: (p) => (
        <span className="text-[12px] text-on-surface-muted">
          {p.effectiveCalendarType} {p.calendarType ? "(Override)" : "(Inherited)"}
        </span>
      ),
    },
    {
      key: "minStaff",
      header: "Default Min Staff",
      align: "right",
      render: (p) => p.defaultMinStaff,
    },
    {
      key: "actions",
      header: "",
      align: "right",
      render: (p) => (
        <button
          type="button"
          onClick={() => deleteMutation.mutate(p.id)}
          className="p-1.5 text-on-surface-muted hover:text-on-gap"
          aria-label="Delete process"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Processes"
        subtitle="Define brand processes (CS, ACC, NDR, RETENTION) and minimum daily staffing."
        actions={
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
          >
            <Plus className="w-4 h-4" />
            Add Process
          </button>
        }
      />
      <DataTable columns={columns} data={processes} keyExtractor={(p) => p.id} />

      <Modal open={open} onClose={() => setOpen(false)} title="Add Process">
        <div className="space-y-3">
          <div>
            <label className="block text-[13px] font-medium mb-1">Brand</label>
            <select
              value={brandId}
              onChange={(e) => setBrandId(Number(e.target.value))}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              {brands.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Process Name</label>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Calendar Override</label>
            <select
              value={calendarType}
              onChange={(e) => setCalendarType(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              <option value="">Inherit from Brand</option>
              <option value="ALL_365">ALL_365</option>
              <option value="DAILY_EXCEPT_HOLIDAYS">DAILY_EXCEPT_HOLIDAYS</option>
              <option value="SUNDAYS_AND_HOLIDAYS_OFF">SUNDAYS_AND_HOLIDAYS_OFF</option>
            </select>
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Default Min Staff</label>
            <input
              type="number"
              min={0}
              value={defaultMinStaff}
              onChange={(e) => setDefaultMinStaff(Number(e.target.value))}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px] tabular-nums"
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
              disabled={!name || createMutation.isPending}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-50"
            >
              Save Process
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
