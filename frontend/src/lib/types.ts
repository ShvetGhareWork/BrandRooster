export type CalendarType = "ALL_365" | "DAILY_EXCEPT_HOLIDAYS" | "SUNDAYS_AND_HOLIDAYS_OFF";
export type EntryStatus = "WORKING" | "WEEKLY_OFF" | "HOLIDAY" | "LEAVE" | "COMP_OFF";
export type EntrySource = "GENERATED" | "MANUAL" | "LOCKED";
export type ConflictSeverity = "MANDATORY" | "PREFERENCE";
export type RosterStatus = "DRAFT" | "PUBLISHED";

export interface Pod {
  id: number;
  name: string;
  leadEmployeeId: number | null;
  leadEmployeeName: string | null;
}

export interface Employee {
  id: number;
  name: string;
  email: string;
  podId: number | null;
  podName: string | null;
  role: string;
  active: boolean;
}

export interface Brand {
  id: number;
  name: string;
  calendarType: CalendarType;
  notes: string | null;
}

export interface ProcessItem {
  id: number;
  brandId: number;
  brandName: string | null;
  name: string;
  calendarType: CalendarType | null;
  effectiveCalendarType: CalendarType | null;
  defaultMinStaff: number;
}

export interface ProcessDayRule {
  id: number;
  processId: number;
  weekday: string | null;
  specificDate: string | null;
  minStaff: number;
}

export interface Assignment {
  id: number;
  employeeId: number;
  employeeName: string | null;
  processId: number;
  processName: string | null;
  brandId: number | null;
  brandName: string | null;
  isBackup: boolean;
}

export interface PublicHoliday {
  id: number;
  date: string;
  name: string;
  appliesToAll: boolean;
  brandIds: number[];
}

export interface WeeklyOffRule {
  id: number;
  employeeId: number;
  employeeName: string | null;
  offsPerWeek: number;
  preferredDays: string[];
  isMandatory: boolean;
}

export interface TimeOff {
  id: number;
  employeeId: number;
  employeeName: string | null;
  startDate: string;
  endDate: string;
  type: "LEAVE" | "COMP_OFF";
  status: "PENDING" | "APPROVED";
  reason: string | null;
}

export interface SuggestedFix {
  employeeId: number;
  employeeName: string;
  isBackup: boolean;
  samePod: boolean;
  weeklyWorkingDays: number;
  currentStatus: string;
  reason: string;
}

export interface ConflictItem {
  id: number | null;
  severity: ConflictSeverity;
  type: string;
  brandId: number | null;
  brandName: string | null;
  processId: number | null;
  processName: string | null;
  employeeId: number | null;
  employeeName: string | null;
  date: string | null;
  message: string;
  suggestedFixes: SuggestedFix[];
}

export interface RosterSummary {
  id: number;
  year: number;
  month: number;
  status: RosterStatus;
  generatedAt: string;
  overrideReason: string | null;
  mandatoryConflictCount: number;
  preferenceWarningCount: number;
}

export interface RosterEntry {
  id: number;
  employeeId: number;
  employeeName: string;
  podId: number | null;
  podName: string;
  date: string;
  status: EntryStatus;
  source: EntrySource;
}

export interface ProcessCoverageDay {
  processId: number;
  processName: string;
  brandId: number;
  brandName: string;
  date: string;
  required: number;
  actual: number;
  hasGap: boolean;
}

export interface RosterDetail {
  roster: RosterSummary;
  entries: RosterEntry[];
  conflicts: ConflictItem[];
  coverage: ProcessCoverageDay[];
}

export interface EditEntryPreview {
  employeeId: number;
  employeeName: string;
  date: string;
  currentStatus: EntryStatus;
  proposedStatus: EntryStatus;
  beforeCoverage: ProcessCoverageDay[];
  afterCoverage: ProcessCoverageDay[];
  newConflicts: ConflictItem[];
}

export interface ImpactedProcess {
  brandId: number | null;
  brandName: string | null;
  processId: number;
  processName: string;
  date: string;
  required: number;
  beforeActual: number;
  afterActual: number;
  suggestedFixes: SuggestedFix[];
}

export interface ChangePreview {
  employeeId: number;
  employeeName: string;
  startDate: string;
  endDate: string;
  targetStatus: EntryStatus;
  impacts: ImpactedProcess[];
  hasGaps: boolean;
}

export interface ChangeLogItem {
  id: number;
  rosterId: number;
  who: string;
  what: string;
  before: string | null;
  after: string | null;
  createdAt: string;
}

export interface DashboardData {
  roster: RosterSummary | null;
  totalEmployees: number;
  totalBrands: number;
  totalProcesses: number;
  mandatoryConflicts: number;
  preferenceWarnings: number;
  totalOperatingProcessDays: number;
  coveredProcessDays: number;
  coveragePercent: number;
  topConflicts: ConflictItem[];
}
