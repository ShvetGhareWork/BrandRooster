package com.rooster.engine;

import com.rooster.engine.model.*;
import com.rooster.engine.model.RosterInput.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

public class RosterValidator {

    private final SuggestionEngine suggestionEngine;

    public RosterValidator(SuggestionEngine suggestionEngine) {
        this.suggestionEngine = suggestionEngine;
    }

    public List<EngineConflict> validate(
            RosterInput input,
            Map<Long, Map<LocalDate, EntryStatus>> grid,
            Map<Long, Map<LocalDate, Integer>> demand
    ) {
        List<EngineConflict> conflicts = new ArrayList<>();
        YearMonth ym = YearMonth.of(input.year(), input.month());
        int daysInMonth = ym.lengthOfMonth();

        Map<Long, EngineEmployee> empMap = new HashMap<>();
        for (EngineEmployee e : input.employees()) {
            if (e.active()) empMap.put(e.id(), e);
        }
        Map<Long, EngineBrand> brandMap = new HashMap<>();
        for (EngineBrand b : input.brands()) brandMap.put(b.id(), b);
        Map<Long, EngineProcess> processMap = new HashMap<>();
        for (EngineProcess p : input.processes()) processMap.put(p.id(), p);

        // Primary and total assignments per process
        Map<Long, List<Long>> primaryByProcess = new HashMap<>();
        Map<Long, List<Long>> allAssignedByProcess = new HashMap<>();
        Map<Long, List<Long>> processesByEmployee = new HashMap<>();

        for (EngineAssignment a : input.assignments()) {
            if (!empMap.containsKey(a.employeeId())) continue;
            allAssignedByProcess.computeIfAbsent(a.processId(), k -> new ArrayList<>()).add(a.employeeId());
            if (!a.isBackup()) {
                primaryByProcess.computeIfAbsent(a.processId(), k -> new ArrayList<>()).add(a.employeeId());
                processesByEmployee.computeIfAbsent(a.employeeId(), k -> new ArrayList<>()).add(a.processId());
            }
        }

        // 1. OVERLAP: WORKING on an APPROVED LEAVE/COMP_OFF day
        for (EngineTimeOff to : input.timeOffs()) {
            if (to.status() != TimeOffStatus.APPROVED) continue;
            EngineEmployee emp = empMap.get(to.employeeId());
            if (emp == null) continue;
            Map<LocalDate, EntryStatus> empGrid = grid.getOrDefault(emp.id(), Map.of());
            for (LocalDate d = to.startDate(); !d.isAfter(to.endDate()); d = d.plusDays(1)) {
                if (d.getYear() != input.year() || d.getMonthValue() != input.month()) continue;
                if (empGrid.get(d) == EntryStatus.WORKING) {
                    conflicts.add(new EngineConflict(
                            ConflictSeverity.MANDATORY,
                            ConflictType.OVERLAP,
                            null, null, null, null,
                            emp.id(), emp.name(), d,
                            emp.name() + " is scheduled WORKING on " + d + " despite approved " + to.type() + ".",
                            List.of()
                    ));
                }
            }
        }

        // 2. Coverage checks per process & date
        // Track gaps per (employeeId, date) for MULTI_BRAND_GAP
        Map<Long, Map<LocalDate, List<EngineProcess>>> gapsByUnavailableEmpDate = new HashMap<>();

        for (EngineProcess process : input.processes()) {
            EngineBrand brand = brandMap.get(process.brandId());
            if (brand == null) continue;
            List<Long> primaries = primaryByProcess.getOrDefault(process.id(), List.of());
            List<Long> allAssigned = allAssignedByProcess.getOrDefault(process.id(), List.of());
            Map<LocalDate, Integer> procDemand = demand.getOrDefault(process.id(), Map.of());

            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate date = ym.atDay(day);
                int required = procDemand.getOrDefault(date, 0);
                if (required <= 0) continue;

                int actual = 0;
                for (Long empId : allAssigned) {
                    if (grid.getOrDefault(empId, Map.of()).get(date) == EntryStatus.WORKING) {
                        actual++;
                    }
                }

                if (actual < required) {
                    List<SuggestedFix> fixes = suggestionEngine.suggestFixes(input, grid, demand, process.id(), date);

                    // Record which unavailable primary employees contributed to this gap
                    for (Long empId : primaries) {
                        EntryStatus st = grid.getOrDefault(empId, Map.of()).getOrDefault(date, EntryStatus.WORKING);
                        if (st.isOffOrUnavailable()) {
                            gapsByUnavailableEmpDate
                                    .computeIfAbsent(empId, k -> new HashMap<>())
                                    .computeIfAbsent(date, k -> new ArrayList<>())
                                    .add(process);
                        }
                    }

                    if (primaries.size() <= 1 && actual == 0) {
                        Long soleEmpId = primaries.isEmpty() ? null : primaries.get(0);
                        String soleName = soleEmpId != null && empMap.containsKey(soleEmpId) ? empMap.get(soleEmpId).name() : "sole resource";
                        conflicts.add(new EngineConflict(
                                ConflictSeverity.MANDATORY,
                                ConflictType.SINGLE_RESOURCE_UNAVAILABLE,
                                brand.id(), brand.name(), process.id(), process.name(),
                                soleEmpId, soleEmpId != null ? soleName : null, date,
                                brand.name() + " " + process.name() + " has no coverage on " + date + " because " + soleName + " is unavailable.",
                                fixes
                        ));
                    } else if (actual == 0) {
                        conflicts.add(new EngineConflict(
                                ConflictSeverity.MANDATORY,
                                ConflictType.NO_ONE_AVAILABLE,
                                brand.id(), brand.name(), process.id(), process.name(),
                                null, null, date,
                                brand.name() + " " + process.name() + " requires " + required + " staff on " + date + ", but 0 assigned employees are available.",
                                fixes
                        ));
                    } else {
                        conflicts.add(new EngineConflict(
                                ConflictSeverity.MANDATORY,
                                ConflictType.COVERAGE_GAP,
                                brand.id(), brand.name(), process.id(), process.name(),
                                null, null, date,
                                brand.name() + " " + process.name() + " has " + actual + " of " + required + " required staff on " + date + ".",
                                fixes
                        ));
                    }
                }
            }
        }

        // 3. MULTI_BRAND_GAP
        for (Map.Entry<Long, Map<LocalDate, List<EngineProcess>>> empEntry : gapsByUnavailableEmpDate.entrySet()) {
            EngineEmployee emp = empMap.get(empEntry.getKey());
            if (emp == null) continue;
            for (Map.Entry<LocalDate, List<EngineProcess>> dateEntry : empEntry.getValue().entrySet()) {
                LocalDate date = dateEntry.getKey();
                List<EngineProcess> gappedProcesses = dateEntry.getValue();
                Set<String> brandNames = new LinkedHashSet<>();
                for (EngineProcess p : gappedProcesses) {
                    EngineBrand b = brandMap.get(p.brandId());
                    if (b != null) brandNames.add(b.name() + " (" + p.name() + ")");
                }
                if (brandNames.size() >= 2) {
                    conflicts.add(new EngineConflict(
                            ConflictSeverity.MANDATORY,
                            ConflictType.MULTI_BRAND_GAP,
                            null, null, null, null,
                            emp.id(), emp.name(), date,
                            emp.name() + "'s absence on " + date + " causes coverage gaps across " + brandNames.size() + " brands: " + String.join(", ", brandNames) + ".",
                            List.of()
                    ));
                }
            }
        }

        // 4. WEEKLY_OFF_MISSING & PREFERRED_OFF_NOT_HONOURED
        Map<Long, EngineWeeklyOffRule> ruleMap = new HashMap<>();
        for (EngineWeeklyOffRule r : input.weeklyOffRules()) {
            ruleMap.put(r.employeeId(), r);
        }

        for (EngineEmployee emp : empMap.values()) {
            EngineWeeklyOffRule rule = ruleMap.getOrDefault(
                    emp.id(),
                    new EngineWeeklyOffRule(emp.id(), 1, List.of(), true)
            );
            Map<LocalDate, EntryStatus> empGrid = grid.getOrDefault(emp.id(), Map.of());

            for (int weekStartDay = 1; weekStartDay <= daysInMonth; weekStartDay += 7) {
                int weekEndDay = Math.min(weekStartDay + 6, daysInMonth);
                int blockLen = weekEndDay - weekStartDay + 1;
                if (blockLen < 7) continue; // Only enforce full 7-day blocks

                int offCount = 0;
                boolean preferredHonoured = rule.preferredDays().isEmpty();

                for (int d = weekStartDay; d <= weekEndDay; d++) {
                    LocalDate date = ym.atDay(d);
                    EntryStatus st = empGrid.getOrDefault(date, EntryStatus.WORKING);
                    if (st == EntryStatus.WEEKLY_OFF || st == EntryStatus.HOLIDAY) {
                        offCount++;
                        if (rule.preferredDays().contains(date.getDayOfWeek())) {
                            preferredHonoured = true;
                        }
                    }
                }

                LocalDate weekStart = ym.atDay(weekStartDay);
                if (rule.isMandatory() && offCount < rule.offsPerWeek()) {
                    conflicts.add(new EngineConflict(
                            ConflictSeverity.MANDATORY,
                            ConflictType.WEEKLY_OFF_MISSING,
                            null, null, null, null,
                            emp.id(), emp.name(), weekStart,
                            emp.name() + " only received " + offCount + " of " + rule.offsPerWeek() + " required weekly off(s) in week starting " + weekStart + ".",
                            List.of()
                    ));
                } else if (!preferredHonoured) {
                    conflicts.add(new EngineConflict(
                            ConflictSeverity.PREFERENCE,
                            ConflictType.PREFERRED_OFF_NOT_HONOURED,
                            null, null, null, null,
                            emp.id(), emp.name(), weekStart,
                            emp.name() + "'s preferred off day (" + rule.preferredDays() + ") could not be honoured in week starting " + weekStart + ".",
                            List.of()
                    ));
                }
            }
        }

        // 5. UNFAIR_DISTRIBUTION (Sunday work skew)
        Map<Long, Integer> sundayWorkCount = new HashMap<>();
        for (EngineEmployee emp : empMap.values()) {
            int sundaysWorked = 0;
            Map<LocalDate, EntryStatus> empGrid = grid.getOrDefault(emp.id(), Map.of());
            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate date = ym.atDay(day);
                if (date.getDayOfWeek() == DayOfWeek.SUNDAY && empGrid.get(date) == EntryStatus.WORKING) {
                    sundaysWorked++;
                }
            }
            sundayWorkCount.put(emp.id(), sundaysWorked);
        }

        // Check within each multi-employee process
        for (EngineProcess process : input.processes()) {
            List<Long> primaries = primaryByProcess.getOrDefault(process.id(), List.of());
            if (primaries.size() < 2) continue;
            int minSun = Integer.MAX_VALUE;
            int maxSun = Integer.MIN_VALUE;
            Long maxEmpId = null;
            for (Long empId : primaries) {
                int c = sundayWorkCount.getOrDefault(empId, 0);
                if (c < minSun) minSun = c;
                if (c > maxSun) {
                    maxSun = c;
                    maxEmpId = empId;
                }
            }
            if (maxEmpId != null && (maxSun - minSun) >= 3 && maxSun >= 3) {
                EngineEmployee emp = empMap.get(maxEmpId);
                EngineBrand brand = brandMap.get(process.brandId());
                if (emp != null && brand != null) {
                    conflicts.add(new EngineConflict(
                            ConflictSeverity.PREFERENCE,
                            ConflictType.UNFAIR_DISTRIBUTION,
                            brand.id(), brand.name(), process.id(), process.name(),
                            emp.id(), emp.name(), null,
                            emp.name() + " is scheduled for " + maxSun + " Sundays on " + brand.name() + " " + process.name() + ", compared to " + minSun + " for peers.",
                            List.of()
                    ));
                }
            }
        }

        return conflicts;
    }
}
