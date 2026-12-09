"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import {
  AlertTriangle,
  ArrowLeftRight,
  Building2,
  CalendarRange,
  ClipboardList,
  GitBranch,
  LayoutDashboard,
  Link2,
  Sparkles,
  Umbrella,
  Users,
  Zap,
} from "lucide-react";
import { api } from "@/lib/api";

const MAIN_NAV = [
  { href: "/", label: "Dashboard", icon: LayoutDashboard },
  { href: "/generate", label: "Generate Roster", icon: Zap },
  { href: "/roster", label: "Roster", icon: CalendarRange },
  { href: "/conflicts", label: "Conflicts", icon: AlertTriangle, showBadge: true },
  { href: "/changes", label: "Changes", icon: ArrowLeftRight },
];

const SETUP_NAV = [
  { href: "/setup/employees", label: "Employees", icon: Users },
  { href: "/setup/brands", label: "Brands", icon: Building2 },
  { href: "/setup/processes", label: "Processes", icon: GitBranch },
  { href: "/setup/pods", label: "Pods", icon: ClipboardList },
  { href: "/setup/assignments", label: "Assignments", icon: Link2 },
  { href: "/setup/holidays", label: "Public Holidays", icon: Umbrella },
  { href: "/setup/availability", label: "Availability", icon: Sparkles },
];

export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const { data: dashboard } = useQuery({
    queryKey: ["dashboard", 2026, 12],
    queryFn: () => api.getDashboard(2026, 12),
    retry: false,
  });

  const conflictCount =
    (dashboard?.mandatoryConflicts ?? 0) + (dashboard?.preferenceWarnings ?? 0);

  return (
    <div className="min-h-screen flex bg-background text-on-background">
      <aside className="w-[232px] shrink-0 bg-sidebar text-on-sidebar min-h-screen flex flex-col justify-between p-4 sticky top-0 h-screen overflow-y-auto">
        <div className="flex flex-col gap-6">
          <div className="px-2 pt-1">
            <div className="text-[15px] font-semibold text-on-sidebar leading-tight">
              Calm Ledger
            </div>
            <div className="text-[12px] text-sidebar-muted">Ops Roster</div>
          </div>

          <nav className="flex flex-col gap-5" aria-label="Main Navigation">
            <div className="flex flex-col gap-1">
              {MAIN_NAV.map((item) => {
                const active =
                  item.href === "/"
                    ? pathname === "/"
                    : pathname.startsWith(item.href);
                const Icon = item.icon;
                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    className={`flex items-center justify-between px-3 py-2 rounded-sm text-[14px] font-medium transition-colors ${
                      active
                        ? "bg-sidebar-active text-on-sidebar"
                        : "text-sidebar-muted hover:text-on-sidebar hover:bg-sidebar-active/70"
                    }`}
                  >
                    <span className="flex items-center gap-3">
                      <Icon className="w-4 h-4 shrink-0" />
                      <span>{item.label}</span>
                    </span>
                    {item.showBadge && conflictCount > 0 && (
                      <span className="px-1.5 py-0.5 rounded-full bg-gap text-on-gap text-[11px] font-semibold tabular-nums">
                        {conflictCount}
                      </span>
                    )}
                  </Link>
                );
              })}
            </div>

            <div className="flex flex-col gap-1">
              <div className="px-3 pb-1 text-[11px] font-semibold uppercase tracking-wider text-sidebar-muted">
                Setup
              </div>
              {SETUP_NAV.map((item) => {
                const active = pathname.startsWith(item.href);
                const Icon = item.icon;
                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    className={`flex items-center gap-3 px-3 py-2 rounded-sm text-[14px] font-medium transition-colors ${
                      active
                        ? "bg-sidebar-active text-on-sidebar"
                        : "text-sidebar-muted hover:text-on-sidebar hover:bg-sidebar-active/70"
                    }`}
                  >
                    <Icon className="w-4 h-4 shrink-0" />
                    <span>{item.label}</span>
                  </Link>
                );
              })}
            </div>
          </nav>
        </div>

        <div className="px-3 pt-4 border-t border-white/10 text-[12px] text-sidebar-muted">
          Demo Period: <span className="text-on-sidebar font-medium tabular-nums">Dec 2026</span>
        </div>
      </aside>

      <main className="flex-1 min-w-0 p-6 overflow-x-hidden">{children}</main>
    </div>
  );
}
