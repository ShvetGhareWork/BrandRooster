"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import { DataTable, Modal, PageHeader, type Column } from "@/components/SharedUI";
import type { Brand, CalendarType } from "@/lib/types";

export default function BrandsPage() {
  const [open, setOpen] = useState(false);
  const [name, setName] = useState("");
  const [calendarType, setCalendarType] = useState<CalendarType>("ALL_365");
  const [notes, setNotes] = useState("");
  const queryClient = useQueryClient();

  const { data: brands = [] } = useQuery({ queryKey: ["brands"], queryFn: api.listBrands });

  const createMutation = useMutation({
    mutationFn: () => api.createBrand({ name, calendarType, notes }),
    onSuccess: () => {
      setOpen(false);
      setName("");
      setNotes("");
      queryClient.invalidateQueries({ queryKey: ["brands"] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: api.deleteBrand,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["brands"] }),
  });

  const columns: Column<Brand>[] = [
    { key: "name", header: "Brand", render: (b) => <span className="font-medium">{b.name}</span> },
    {
      key: "calendar",
      header: "Operating Calendar",
      render: (b) => (
        <span className="px-2 py-0.5 rounded-xs bg-surface-muted border border-border text-[12px] font-medium">
          {b.calendarType}
        </span>
      ),
    },
    { key: "notes", header: "Notes", render: (b) => <span className="text-on-surface-muted">{b.notes || "—"}</span> },
    {
      key: "actions",
      header: "",
      align: "right",
      render: (b) => (
        <button
          type="button"
          onClick={() => deleteMutation.mutate(b.id)}
          className="p-1.5 text-on-surface-muted hover:text-on-gap"
          aria-label="Delete brand"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title="Brands"
        subtitle="Configure client brands and their default operating calendars."
        actions={
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
          >
            <Plus className="w-4 h-4" />
            Add Brand
          </button>
        }
      />
      <div data-tour="brands-table">
        <DataTable columns={columns} data={brands} keyExtractor={(b) => b.id} />
      </div>

      <Modal open={open} onClose={() => setOpen(false)} title="Add Brand">
        <div className="space-y-3">
          <div>
            <label className="block text-[13px] font-medium mb-1">Brand Name</label>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Operating Calendar</label>
            <select
              value={calendarType}
              onChange={(e) => setCalendarType(e.target.value as CalendarType)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              <option value="ALL_365">ALL_365 (Open every day)</option>
              <option value="DAILY_EXCEPT_HOLIDAYS">DAILY_EXCEPT_HOLIDAYS</option>
              <option value="SUNDAYS_AND_HOLIDAYS_OFF">SUNDAYS_AND_HOLIDAYS_OFF</option>
            </select>
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Notes</label>
            <input
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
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
              disabled={!name || createMutation.isPending}
              className="px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-50"
            >
              Save Brand
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
