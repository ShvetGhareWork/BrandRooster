"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import {
  AlertTriangle,
  ArrowLeftRight,
  Building2,
  CalendarRange,
  ClipboardList,
  Compass,
  GitBranch,
  LayoutDashboard,
  Link2,
  LogOut,
  ShieldCheck,
  Sparkles,
  Umbrella,
  Users,
  Zap,
} from "lucide-react";
import { api, clearAuthSession, getAuthSession, type AuthSession } from "@/lib/api";
import { DemoTour, startGuidedTour } from "@/components/DemoTour";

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
  const router = useRouter();
  const queryClient = useQueryClient();
  const [session, setSession] = useState<AuthSession | null>(null);
  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [email, setEmail] = useState("manager@roosterops.io");
  const [role, setRole] = useState("OPS_MANAGER");
  const [authError, setAuthError] = useState<string | null>(null);
  const [signingIn, setSigningIn] = useState(false);

  useEffect(() => {
    const existing = getAuthSession();
    if (existing) {
      setSession(existing);
      return;
    }
    api.loginDemo("manager@roosterops.io", "OPS_MANAGER")
      .then((s) => {
        setSession(s);
        setAuthModalOpen(false);
        queryClient.invalidateQueries();
      })
      .catch(() => {
        // Allow user to sign in manually or skip
        setAuthModalOpen(true);
      });
  }, [queryClient]);

  const { data: dashboard } = useQuery({
    queryKey: ["dashboard", 2026, 12, session?.email],
    queryFn: () => api.getDashboard(2026, 12),
    enabled: !!session,
    retry: false,
  });

  const conflictCount =
    (dashboard?.mandatoryConflicts ?? 0) + (dashboard?.preferenceWarnings ?? 0);

  const handleLogin = async () => {
    setSigningIn(true);
    setAuthError(null);
    try {
      const s = await api.loginDemo(email, role);
      setSession(s);
      setAuthModalOpen(false);
      queryClient.invalidateQueries();
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : "Authentication failed");
    } finally {
      setSigningIn(false);
    }
  };

  const handleLogout = () => {
    clearAuthSession();
    setSession(null);
    setAuthModalOpen(true);
    queryClient.clear();
  };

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

        <div className="px-2 pt-4 border-t border-white/10 space-y-2.5">
          <button
            type="button"
            onClick={() => startGuidedTour(router, pathname)}
            className="w-full flex items-center justify-center gap-2 px-3 py-2 rounded-sm border border-white/15 bg-sidebar-active/60 text-on-sidebar text-[13px] font-medium hover:bg-sidebar-active transition-colors"
          >
            <Compass className="w-4 h-4 shrink-0" />
            <span>Start Guided Tour</span>
          </button>
          <div className="text-[12px] text-sidebar-muted">
            Demo Period: <span className="text-on-sidebar font-medium tabular-nums">Dec 2026</span>
          </div>
          {session ? (
            <div className="flex items-center justify-between gap-2 bg-sidebar-active/70 px-2.5 py-2 rounded-sm">
              <div className="min-w-0">
                <div className="text-[12px] font-medium text-on-sidebar truncate">
                  {session.email}
                </div>
                <div className="text-[10px] text-sidebar-muted uppercase tracking-wider">
                  {session.roles.join(", ")}
                </div>
              </div>
              <button
                type="button"
                onClick={handleLogout}
                title="Sign out"
                className="p-1 text-sidebar-muted hover:text-on-sidebar"
              >
                <LogOut className="w-3.5 h-3.5" />
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={() => setAuthModalOpen(true)}
              className="w-full flex items-center justify-center gap-1.5 px-3 py-1.5 rounded-sm bg-primary text-on-primary text-[12px] font-medium"
            >
              <ShieldCheck className="w-3.5 h-3.5" />
              Sign In
            </button>
          )}
        </div>
      </aside>

      <main className="flex-1 min-w-0 p-6 overflow-x-hidden">
        <DemoTour isAuthenticated={!!session} />
        {children}
      </main>

      {authModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
          <div className="w-full max-w-[420px] bg-surface border border-border rounded-[8px] p-5 space-y-4">
            <div className="flex items-center gap-2">
              <ShieldCheck className="w-5 h-5 text-primary" />
              <h2 className="text-[16px] font-semibold text-on-surface">
                Sign In to Calm Ledger
              </h2>
            </div>
            <p className="text-[13px] text-on-surface-muted">
              Select a role to receive a short-lived signed JWT (15m TTL) for API access.
            </p>
            <div className="space-y-3">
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
                <label className="block text-[13px] font-medium mb-1">Role</label>
                <select
                  value={role}
                  onChange={(e) => {
                    const r = e.target.value;
                    setRole(r);
                    if (r === "OPS_MANAGER") setEmail("manager@roosterops.io");
                    if (r === "POD_LEAD") setEmail("aarav.mehta@roosterops.io");
                    if (r === "EMPLOYEE") setEmail("vikram.singh@roosterops.io");
                  }}
                  className="w-full rounded-sm border border-border px-3 py-2 text-[14px]"
                >
                  <option value="OPS_MANAGER">OPS_MANAGER (Full Access)</option>
                  <option value="POD_LEAD">POD_LEAD (Roster Edits & Changes)</option>
                  <option value="EMPLOYEE">EMPLOYEE (Read-Only + Leave Request)</option>
                </select>
              </div>
              {authError && (
                <div className="p-2.5 rounded-sm bg-gap text-on-gap text-[13px]">
                  {authError}
                </div>
              )}
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setAuthModalOpen(false)}
                  className="flex-1 py-2 rounded-sm border border-border text-[14px] font-medium hover:bg-surface-muted"
                >
                  Skip
                </button>
                <button
                  type="button"
                  disabled={signingIn}
                  onClick={handleLogin}
                  className="flex-1 py-2 rounded-sm bg-primary text-on-primary text-[14px] font-medium hover:bg-primary-hover disabled:opacity-50"
                >
                  {signingIn ? "Signing in..." : "Continue"}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
