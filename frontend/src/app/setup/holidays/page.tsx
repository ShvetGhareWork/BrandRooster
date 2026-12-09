"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { api } from "@/lib/api";
import { DataTable, Modal, PageHeader, type Column } from "@/components/SharedUI";
import type { PublicHoliday } from "@/lib/types";

export default function HolidaysPage() {
  const [open, setOpen] = useState(false);
  const [date, setDate] = useState("2026-12-25");
  const [name, setName] = useState("");
  const [appliesToAll, setAppliesToAll] = useState(true);
  const [selectedBrandIds, setSelectedBrandIds] = useState<number[]>([]);
  const queryClient = useQueryClient();

  const { data: holidays = [] } = useQuery({ queryKey: ["holidays"], queryFn: api.listHolidays });
  const { data: brands = [] } = useQuery({ queryKey: ["brands"], queryFn: api.listBrands });

  const createMutation = useMutation({
    mutationFn: () =>
      api.createHoliday({
        date,
        name,
        appliesToAll,
        brandIds: appliesToAll ? [] : selectedBrandIds,
      }),
    onSuccess: () => {
      setOpen(false);
      setName("");
      setSelectedBrandIds([]);
      queryClient.invalidateQueries({ queryKey: ["holidays"] });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: api.deleteHoliday,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["holidays"] }),
  });

  const columns: Column<PublicHoliday>[] = [
    { key: "date", header: "Date", render: (h) => <span className="tabular-nums font-medium">{h.date}</span> },
    { key: "name", header: "Holiday Name", render: (h) => h.name },
    {
      key: "scope",
      header: "Scope",
      render: (h) =>
        h.appliesToAll ? (
          <span className="px-2 py-0.5 rounded-full bg-holiday text-on-holiday text-[11px] font-semibold">
            All Brands
          </span>
        ) : (
          <span className="text-[13px] text-on-surface-muted tabular-nums">
            {h.brandIds.length} selected brand(s)
          </span>
        ),
    },
    {
      key: "actions",
      header: "",
      align: "right",
      render: (h) => (
        <button
          type="button"
          onClick={() => deleteMutation.mutate(h.id)}
          className="p-1.5 text-on-surface-muted hover:text-on-gap"
          aria-label="Delete holiday"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      ),
    },
  ];

  const toggleBrand = (id: number) => {
    setSelectedBrandIds((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]
    );
  };

  return (
    <div>
      <PageHeader
        title="Public Holidays"
        subtitle="Configure global or brand-specific holidays that close non-365 operating calendars."
        actions={
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover"
          >
            <Plus className="w-4 h-4" />
            Add Holiday
          </button>
        }
      />
      <DataTable columns={columns} data={holidays} keyExtractor={(h) => h.id} />

      <Modal open={open} onClose={() => setOpen(false)} title="Add Public Holiday">
        <div className="space-y-3">
          <div>
            <label className="block text-[13px] font-medium mb-1">Date</label>
            <input
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px] tabular-nums"
            />
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Holiday Name</label>
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            />
          </div>
          <label className="flex items-center gap-2 text-[14px]">
            <input
              type="checkbox"
              checked={appliesToAll}
              onChange={(e) => setAppliesToAll(e.target.checked)}
            />
            <span>Applies to all brands</span>
          </label>
          {!appliesToAll && (
            <div className="max-h-40 overflow-y-auto border border-border rounded-sm p-2 space-y-1">
              {brands.map((b) => (
                <label key={b.id} className="flex items-center gap-2 text-[13px]">
                  <input
                    type="checkbox"
                    checked={selectedBrandIds.includes(b.id)}
                    onChange={() => toggleBrand(b.id)}
                  />
                  <span>{b.name}</span>
                </label>
              ))}
            </div>
          )}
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
              Save Holiday
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
