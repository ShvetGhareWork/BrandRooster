"use client";

import { useEffect, useRef, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { driver, type Driver } from "driver.js";
import "driver.js/dist/driver.css";
import { Compass, X } from "lucide-react";

const DISMISSED_KEY = "calm_ledger_tour_dismissed_v1";
const STEP_KEY = "calm_ledger_tour_step_v1";

interface TourStepConfig {
  route: string;
  selector: string;
  title: string;
  description: string;
  side?: "top" | "bottom" | "left" | "right";
}

const TOUR_STEPS: TourStepConfig[] = [
  {
    route: "/",
    selector: '[data-tour="dashboard-kpis"]',
    title: "1. Operations Dashboard",
    description:
      "Track monthly coverage health, mandatory conflicts (which block publishing), preference warnings, and active workforce at a glance.",
    side: "bottom",
  },
  {
    route: "/setup/brands",
    selector: '[data-tour="brands-table"]',
    title: "2. Brands & Single-Resource Risk",
    description:
      "About 80% of brands (like AuraSkin on ALL_365) rely on a single primary employee—meaning any weekly off or leave immediately creates a coverage risk.",
    side: "top",
  },
  {
    route: "/generate",
    selector: '[data-tour="generate-card"]',
    title: "3. Generate Monthly Roster",
    description:
      "Run the 6-step deterministic scheduling engine. It locks approved leaves, marks closed days, places weekly offs, runs a repair pass, and flags unavoidable gaps.",
    side: "right",
  },
  {
    route: "/roster",
    selector: '[data-tour="roster-grid"]',
    title: "4. Company Roster & Red Gap Cells",
    description:
      "Every cell pairs color with text (W, WO, PH, L, CO) and stripes. Red cells in the bottom Coverage row highlight gaps; click any cell for a live-validated manual edit.",
    side: "top",
  },
  {
    route: "/conflicts",
    selector: '[data-tour="conflicts-table"]',
    title: "5. Conflicts & Suggest Fix",
    description:
      "Review plain-English explanations for every mandatory gap or preference warning, and click Suggest Fix to rank backup and same-pod cover candidates.",
    side: "top",
  },
  {
    route: "/changes",
    selector: '[data-tour="changes-preview"]',
    title: "6. Sudden-Leave Impact & Audit Log",
    description:
      "Preview how a last-minute leave affects coverage before saving, assign a backup employee for affected dates only, and inspect the immutable Change Log below.",
    side: "top",
  },
];

export function startGuidedTour(router: ReturnType<typeof useRouter>, pathname: string) {
  if (typeof window === "undefined") return;
  sessionStorage.setItem(STEP_KEY, "0");
  window.dispatchEvent(new CustomEvent("rooster:start-tour"));
  if (pathname !== TOUR_STEPS[0].route) {
    router.push(TOUR_STEPS[0].route);
  }
}

export function DemoTour({ isAuthenticated }: { isAuthenticated: boolean }) {
  const router = useRouter();
  const pathname = usePathname();
  const driverRef = useRef<Driver | null>(null);
  const [showBanner, setShowBanner] = useState(false);
  const [activeStep, setActiveStep] = useState<number | null>(null);

  // Check first-visit banner & resume active step on mount
  useEffect(() => {
    if (typeof window === "undefined" || !isAuthenticated) return;
    const savedStep = sessionStorage.getItem(STEP_KEY);
    if (savedStep !== null && !Number.isNaN(Number(savedStep))) {
      setActiveStep(Number(savedStep));
      setShowBanner(false);
      return;
    }
    const dismissed = localStorage.getItem(DISMISSED_KEY);
    if (!dismissed) {
      setShowBanner(true);
    }
  }, [isAuthenticated]);

  // Listen for sidebar "Start Guided Tour" event
  useEffect(() => {
    const onStart = () => {
      setShowBanner(false);
      setActiveStep(0);
    };
    window.addEventListener("rooster:start-tour", onStart);
    return () => window.removeEventListener("rooster:start-tour", onStart);
  }, []);

  // Run driver.js highlight whenever activeStep or pathname changes
  useEffect(() => {
    if (!isAuthenticated || activeStep === null) return;
    const step = TOUR_STEPS[activeStep];
    if (!step) {
      sessionStorage.removeItem(STEP_KEY);
      setActiveStep(null);
      return;
    }

    if (pathname !== step.route) {
      router.push(step.route);
      return;
    }

    let cancelled = false;
    let attempts = 0;

    const tryHighlight = () => {
      if (cancelled) return;
      const targetEl = document.querySelector(step.selector);
      if (!targetEl && attempts < 15) {
        attempts++;
        setTimeout(tryHighlight, 100);
        return;
      }

      driverRef.current?.destroy();

      const isFirst = activeStep === 0;
      const isLast = activeStep === TOUR_STEPS.length - 1;

      const d = driver({
        animate: true,
        allowClose: true,
        overlayOpacity: 0.35,
        popoverClass: "calm-ledger-popover",
        showProgress: true,
        progressText: `Step ${activeStep + 1} of ${TOUR_STEPS.length}`,
        nextBtnText: isLast ? "Finish" : "Next →",
        prevBtnText: "← Back",
        showButtons: isFirst ? ["next", "close"] : ["previous", "next", "close"],
        onNextClick: () => {
          d.destroy();
          if (isLast) {
            sessionStorage.removeItem(STEP_KEY);
            localStorage.setItem(DISMISSED_KEY, "true");
            setActiveStep(null);
          } else {
            const next = activeStep + 1;
            sessionStorage.setItem(STEP_KEY, String(next));
            setActiveStep(next);
          }
        },
        onPrevClick: () => {
          d.destroy();
          const prev = Math.max(0, activeStep - 1);
          sessionStorage.setItem(STEP_KEY, String(prev));
          setActiveStep(prev);
        },
        onCloseClick: () => {
          d.destroy();
          sessionStorage.removeItem(STEP_KEY);
          localStorage.setItem(DISMISSED_KEY, "true");
          setActiveStep(null);
        },
      });

      driverRef.current = d;
      d.highlight({
        element: (targetEl as HTMLElement) || undefined,
        popover: {
          title: step.title,
          description: step.description,
          side: step.side || "bottom",
          align: "start",
        },
      });
    };

    const timer = setTimeout(tryHighlight, 120);
    return () => {
      cancelled = true;
      clearTimeout(timer);
    };
  }, [activeStep, pathname, isAuthenticated, router]);

  // Cleanup on unmount
  useEffect(() => {
    return () => {
      driverRef.current?.destroy();
    };
  }, []);

  if (!isAuthenticated || !showBanner) return null;

  return (
    <div className="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-[8px] border border-primary/30 bg-primary-soft px-4 py-3">
      <div className="flex items-center gap-3">
        <div className="w-8 h-8 rounded-sm bg-primary text-on-primary flex items-center justify-center shrink-0">
          <Compass className="w-4 h-4" />
        </div>
        <div>
          <div className="text-[14px] font-semibold text-on-surface">
            Welcome to Calm Ledger — Smart Roster Management
          </div>
          <div className="text-[13px] text-on-surface-muted">
            Take a quick 6-step guided tour across Dashboard, Brands, Roster Generation, Coverage Gaps, Conflicts, and Sudden-Leave Changes.
          </div>
        </div>
      </div>
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => {
            setShowBanner(false);
            startGuidedTour(router, pathname);
          }}
          className="px-3.5 py-1.5 rounded-sm bg-primary text-on-primary text-[13px] font-medium hover:bg-primary-hover"
        >
          Start 6-Step Tour
        </button>
        <button
          type="button"
          onClick={() => {
            localStorage.setItem(DISMISSED_KEY, "true");
            setShowBanner(false);
          }}
          className="p-1.5 rounded-sm text-on-surface-muted hover:text-on-surface"
          aria-label="Dismiss welcome banner"
        >
          <X className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
}
