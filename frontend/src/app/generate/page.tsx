"use client";

import { useState } from "react";
import Link from "next/link";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { CheckCircle2, Zap } from "lucide-react";
import { api } from "@/lib/api";
import { Card, PageHeader } from "@/components/SharedUI";
import type { RosterSummary } from "@/lib/types";

export default function GenerateRosterPage() {
  const [year, setYear] = useState(2026);
  const [month, setMonth] = useState(12);
  const [result, setResult] = useState<RosterSummary | null>(null);
  const queryClient = useQueryClient();

  const mutation = useMutation({
    mutationFn: () => api.generateRoster(year, month),
    onSuccess: (data) => {
      setResult(data);
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
      queryClient.invalidateQueries({ queryKey: ["roster"] });
    },
  });

  return (
    <div>
      <PageHeader
        title="Generate Monthly Roster"
        subtitle="Run the 6-step deterministic scheduling engine using current brands, processes, holidays, and approved leaves."
      />

      <div data-tour="generate-card" className="max-w-[560px]">
      <Card className="p-6">
        <div className="grid grid-cols-2 gap-4 mb-5">
          <div>
            <label className="block text-[13px] font-medium mb-1">Year</label>
            <input
              type="number"
              value={year}
              onChange={(e) => setYear(Number(e.target.value))}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px] tabular-nums"
            />
          </div>
          <div>
            <label className="block text-[13px] font-medium mb-1">Month</label>
            <select
              value={month}
              onChange={(e) => setMonth(Number(e.target.value))}
              className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
            >
              {Array.from({ length: 12 }, (_, i) => i + 1).map((m) => (
                <option key={m} value={m}>
                  {new Date(2026, m - 1, 1).toLocaleString("en-US", { month: "long" })} ({m})
                </option>
              ))}
            </select>
          </div>
        </div>

        <button
          type="button"
          onClick={() => mutation.mutate()}
          disabled={mutation.isPending}
          className="inline-flex items-center gap-2 px-5 py-2.5 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-60"
        >
          <Zap className="w-4 h-4" />
          {mutation.isPending ? "Generating Roster..." : "Generate Roster"}
        </button>

        {mutation.isError && (
          <div className="mt-4 p-3 rounded-sm bg-gap text-on-gap text-[13px]">
            {mutation.error instanceof Error ? mutation.error.message : "Generation failed"}
          </div>
        )}

        {result && (
          <div className="mt-6 p-4 rounded-sm bg-surface-muted border border-border space-y-3">
            <div className="flex items-center gap-2 text-on-working font-semibold text-[14px]">
              <CheckCircle2 className="w-4 h-4" />
              Roster #{result.id} generated for {result.year}-
              {String(result.month).padStart(2, "0")} ({result.status})
            </div>
            <div className="grid grid-cols-2 gap-3 text-[13px]">
              <div className="p-2.5 rounded-xs bg-gap/60 text-on-gap font-medium tabular-nums">
                Mandatory Conflicts: {result.mandatoryConflictCount}
              </div>
              <div className="p-2.5 rounded-xs bg-warning/70 text-on-warning font-medium tabular-nums">
                Preference Warnings: {result.preferenceWarningCount}
              </div>
            </div>
            <div className="flex gap-3 pt-1">
              <Link
                href="/roster"
                className="px-3.5 py-2 rounded-sm bg-primary text-on-primary text-[13px] font-medium hover:bg-primary-hover"
              >
                View Roster Grid
              </Link>
              <Link
                href="/conflicts"
                className="px-3.5 py-2 rounded-sm border border-border bg-surface text-[13px] font-medium hover:bg-surface-muted"
              >
                Review Conflicts
              </Link>
            </div>
          </div>
        )}
      </Card>
      </div>
    </div>
  );
}
