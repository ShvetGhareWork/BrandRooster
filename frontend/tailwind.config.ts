import type { Config } from "tailwindcss";

const config: Config = {
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        background: "#F6F5F1",
        "on-background": "#1F2933",
        surface: "#FFFFFF",
        "on-surface": "#1F2933",
        "surface-muted": "#F9F8F5",
        "on-surface-muted": "#6B7280",
        "surface-sunday": "#F1EFE9",
        border: "#E3E0D8",
        "border-subtle": "#ECEAE3",
        primary: "#0F766E",
        "on-primary": "#FFFFFF",
        "primary-hover": "#115E59",
        "primary-soft": "#E6F4F2",
        sidebar: "#12303A",
        "on-sidebar": "#F1F5F9",
        "sidebar-muted": "#94A3B8",
        "sidebar-active": "#1C4350",
        accent: "#D97706",
        working: "#DCF2E4",
        "on-working": "#166534",
        "weekly-off": "#E5EAF0",
        "on-weekly-off": "#475569",
        holiday: "#EDE4F7",
        "on-holiday": "#6B21A8",
        leave: "#FCEFD2",
        "on-leave": "#92400E",
        "comp-off": "#D9EEF9",
        "on-comp-off": "#075985",
        gap: "#FBDADA",
        "on-gap": "#B91C1C",
        warning: "#FEF3C7",
        "on-warning": "#854D0E",
      },
      borderRadius: {
        DEFAULT: "8px",
        md: "8px",
        sm: "6px",
        xs: "4px",
      },
      fontFamily: {
        sans: ["Inter", "system-ui", "sans-serif"],
      },
      fontSize: {
        "page-title": ["24px", { lineHeight: "32px", letterSpacing: "-0.02em", fontWeight: "600" }],
        "stat-value": ["28px", { lineHeight: "34px", letterSpacing: "-0.02em", fontWeight: "600" }],
      },
    },
  },
  plugins: [],
};

export default config;
