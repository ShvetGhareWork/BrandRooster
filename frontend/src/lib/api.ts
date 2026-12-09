import type {
  Assignment,
  Brand,
  ChangeLogItem,
  ChangePreview,
  ConflictItem,
  DashboardData,
  EditEntryPreview,
  Employee,
  EntryStatus,
  Pod,
  ProcessCoverageDay,
  ProcessDayRule,
  ProcessItem,
  PublicHoliday,
  RosterDetail,
  RosterSummary,
  TimeOff,
  WeeklyOffRule,
} from "./types";

const rawBase = (process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080/api").replace(/\/+$/, "");
const API_BASE = rawBase.endsWith("/api") ? rawBase : `${rawBase}/api`;
const TOKEN_KEY = "rooster_access_token";
const USER_KEY = "rooster_auth_user";

export interface AuthSession {
  email: string;
  roles: string[];
  accessToken: string;
}

export function getAuthSession(): AuthSession | null {
  if (typeof window === "undefined") return null;
  const token = sessionStorage.getItem(TOKEN_KEY);
  const rawUser = sessionStorage.getItem(USER_KEY);
  if (!token || !rawUser) return null;
  try {
    const parsed = JSON.parse(rawUser);
    return { email: parsed.email, roles: parsed.roles, accessToken: token };
  } catch {
    return null;
  }
}

export function clearAuthSession() {
  if (typeof window === "undefined") return;
  sessionStorage.removeItem(TOKEN_KEY);
  sessionStorage.removeItem(USER_KEY);
}

async function request<T>(path: string, options?: RequestInit, skipAuth = false): Promise<T> {
  const session = skipAuth ? null : getAuthSession();
  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(session?.accessToken ? { Authorization: `Bearer ${session.accessToken}` } : {}),
      ...(options?.headers || {}),
    },
  });
  if (res.status === 401 && !skipAuth) {
    clearAuthSession();
  }
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const err = await res.json();
      if (err?.message) message = err.message;
    } catch {
      // ignore parse error
    }
    throw new Error(message);
  }
  if (res.status === 204) return undefined as T;
  return res.json();
}

export const api = {
  loginDemo: async (email: string, role: string): Promise<AuthSession> => {
    clearAuthSession();
    const res = await request<{ accessToken: string; email: string; roles: string[] }>(
      "/auth/token",
      {
        method: "POST",
        body: JSON.stringify({ email, role }),
      },
      true
    );
    if (typeof window !== "undefined") {
      sessionStorage.setItem(TOKEN_KEY, res.accessToken);
      sessionStorage.setItem(USER_KEY, JSON.stringify({ email: res.email, roles: res.roles }));
    }
    return { accessToken: res.accessToken, email: res.email, roles: res.roles };
  },
  downloadCsv: async (id: number) => {
    const session = getAuthSession();
    const res = await fetch(`${API_BASE}/rosters/${id}/export.csv`, {
      headers: session?.accessToken ? { Authorization: `Bearer ${session.accessToken}` } : {},
    });
    if (!res.ok) throw new Error(`Export failed (${res.status})`);
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `roster-${id}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  },

  // Dashboard & Roster
  getDashboard: (year = 2026, month = 12) =>
    request<DashboardData>(`/dashboard?year=${year}&month=${month}`),
  generateRoster: (year: number, month: number) =>
    request<RosterSummary>("/rosters/generate", {
      method: "POST",
      body: JSON.stringify({ year, month }),
    }),
  getRosterByPeriod: (year = 2026, month = 12) =>
    request<RosterSummary>(`/rosters/by-period?year=${year}&month=${month}`),
  getRosterDetail: (
    id: number,
    filters?: { pod?: number; brand?: number; process?: number; employee?: number }
  ) => {
    const params = new URLSearchParams();
    if (filters?.pod) params.set("pod", String(filters.pod));
    if (filters?.brand) params.set("brand", String(filters.brand));
    if (filters?.process) params.set("process", String(filters.process));
    if (filters?.employee) params.set("employee", String(filters.employee));
    const q = params.toString();
    return request<RosterDetail>(`/rosters/${id}${q ? `?${q}` : ""}`);
  },
  getCoverage: (id: number, brand?: number, process?: number) => {
    const params = new URLSearchParams();
    if (brand) params.set("brand", String(brand));
    if (process) params.set("process", String(process));
    const q = params.toString();
    return request<ProcessCoverageDay[]>(`/rosters/${id}/coverage${q ? `?${q}` : ""}`);
  },
  getConflicts: (id: number) => request<ConflictItem[]>(`/rosters/${id}/conflicts`),
  previewEditEntry: (
    id: number,
    body: { employeeId: number; date: string; status: EntryStatus; reason?: string }
  ) =>
    request<EditEntryPreview>(`/rosters/${id}/entries/preview`, {
      method: "POST",
      body: JSON.stringify(body),
    }),
  editEntry: (
    id: number,
    body: { employeeId: number; date: string; status: EntryStatus; reason?: string }
  ) =>
    request<ConflictItem[]>(`/rosters/${id}/entries`, {
      method: "PUT",
      body: JSON.stringify(body),
    }),
  previewChange: (
    id: number,
    body: {
      employeeId: number;
      startDate: string;
      endDate: string;
      targetStatus: EntryStatus;
      reason?: string;
      coverEmployeeId?: number | null;
    }
  ) =>
    request<ChangePreview>(`/rosters/${id}/changes/preview`, {
      method: "POST",
      body: JSON.stringify(body),
    }),
  applyChange: (
    id: number,
    body: {
      employeeId: number;
      startDate: string;
      endDate: string;
      targetStatus: EntryStatus;
      reason?: string;
      coverEmployeeId?: number | null;
    }
  ) =>
    request<ConflictItem[]>(`/rosters/${id}/changes/apply`, {
      method: "POST",
      body: JSON.stringify(body),
    }),
  getChangeLog: (id: number) => request<ChangeLogItem[]>(`/rosters/${id}/changes/log`),
  publishRoster: (id: number, overrideReason?: string) =>
    request<RosterSummary>(`/rosters/${id}/publish`, {
      method: "POST",
      body: JSON.stringify({ overrideReason: overrideReason || null }),
    }),
  exportCsvUrl: (id: number) => `${API_BASE}/rosters/${id}/export.csv`,

  // Setup CRUD
  listPods: () => request<Pod[]>("/pods"),
  createPod: (body: { name: string; leadEmployeeId?: number | null }) =>
    request<Pod>("/pods", { method: "POST", body: JSON.stringify(body) }),
  updatePod: (id: number, body: { name: string; leadEmployeeId?: number | null }) =>
    request<Pod>(`/pods/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deletePod: (id: number) => request<void>(`/pods/${id}`, { method: "DELETE" }),

  listEmployees: () => request<Employee[]>("/employees"),
  createEmployee: (body: Omit<Employee, "id" | "podName">) =>
    request<Employee>("/employees", { method: "POST", body: JSON.stringify(body) }),
  updateEmployee: (id: number, body: Omit<Employee, "id" | "podName">) =>
    request<Employee>(`/employees/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deleteEmployee: (id: number) => request<void>(`/employees/${id}`, { method: "DELETE" }),

  listBrands: () => request<Brand[]>("/brands"),
  createBrand: (body: Omit<Brand, "id">) =>
    request<Brand>("/brands", { method: "POST", body: JSON.stringify(body) }),
  updateBrand: (id: number, body: Omit<Brand, "id">) =>
    request<Brand>(`/brands/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  deleteBrand: (id: number) => request<void>(`/brands/${id}`, { method: "DELETE" }),

  listProcesses: () => request<ProcessItem[]>("/processes"),
  createProcess: (body: {
    brandId: number;
    name: string;
    calendarType: string | null;
    defaultMinStaff: number;
  }) => request<ProcessItem>("/processes", { method: "POST", body: JSON.stringify(body) }),
  deleteProcess: (id: number) => request<void>(`/processes/${id}`, { method: "DELETE" }),

  listProcessDayRules: () => request<ProcessDayRule[]>("/process-day-rules"),
  createProcessDayRule: (body: {
    processId: number;
    weekday: string | null;
    specificDate: string | null;
    minStaff: number;
  }) => request<ProcessDayRule>("/process-day-rules", { method: "POST", body: JSON.stringify(body) }),
  deleteProcessDayRule: (id: number) =>
    request<void>(`/process-day-rules/${id}`, { method: "DELETE" }),

  listAssignments: () => request<Assignment[]>("/assignments"),
  createAssignment: (body: { employeeId: number; processId: number; isBackup: boolean }) =>
    request<Assignment>("/assignments", { method: "POST", body: JSON.stringify(body) }),
  deleteAssignment: (id: number) => request<void>(`/assignments/${id}`, { method: "DELETE" }),

  listHolidays: () => request<PublicHoliday[]>("/holidays"),
  createHoliday: (body: {
    date: string;
    name: string;
    appliesToAll: boolean;
    brandIds: number[];
  }) => request<PublicHoliday>("/holidays", { method: "POST", body: JSON.stringify(body) }),
  deleteHoliday: (id: number) => request<void>(`/holidays/${id}`, { method: "DELETE" }),

  listWeeklyOffRules: () => request<WeeklyOffRule[]>("/weekly-off-rules"),
  upsertWeeklyOffRule: (body: {
    employeeId: number;
    offsPerWeek: number;
    preferredDays: string[];
    isMandatory: boolean;
  }) => request<WeeklyOffRule>("/weekly-off-rules", { method: "POST", body: JSON.stringify(body) }),

  listTimeOffs: () => request<TimeOff[]>("/time-off"),
  createTimeOff: (body: {
    employeeId: number;
    startDate: string;
    endDate: string;
    type: "LEAVE" | "COMP_OFF";
    status: "PENDING" | "APPROVED";
    reason?: string;
  }) => request<TimeOff>("/time-off", { method: "POST", body: JSON.stringify(body) }),
  deleteTimeOff: (id: number) => request<void>(`/time-off/${id}`, { method: "DELETE" }),
};
