package com.rooster.engine;

import com.rooster.engine.model.*;
import com.rooster.engine.model.RosterInput.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

public class DefaultRosterGenerator implements RosterGenerator {

    private static final int MAX_REPAIR_ROUNDS = 3;

    private final DemandCalculator demandCalculator;
    private final RosterValidator validator;

    public DefaultRosterGenerator() {
        this.demandCalculator = new DemandCalculator();
        this.validator = new RosterValidator(new SuggestionEngine());
    }

    @Override
    public RosterOutput generate(RosterInput input) {
        YearMonth ym = YearMonth.of(input.year(), input.month());
        int daysInMonth = ym.lengthOfMonth();

        List<EngineEmployee> activeEmployees = input.employees().stream()
                .filter(EngineEmployee::active)
                .sorted(Comparator.comparingLong(EngineEmployee::id))
                .toList();

        Map<Long, EngineBrand> brandMap = new HashMap<>();
        for (EngineBrand b : input.brands()) brandMap.put(b.id(), b);

        Map<Long, EngineProcess> processMap = new HashMap<>();
        for (EngineProcess p : input.processes()) processMap.put(p.id(), p);

        Map<Long, List<EngineProcess>> primaryProcessesByEmp = new HashMap<>();
        Map<Long, List<Long>> primaryEmpsByProcess = new HashMap<>();
        Map<Long, List<Long>> allEmpsByProcess = new HashMap<>();

        for (EngineAssignment a : input.assignments()) {
            allEmpsByProcess.computeIfAbsent(a.processId(), k -> new ArrayList<>()).add(a.employeeId());
            if (!a.isBackup()) {
                EngineProcess p = processMap.get(a.processId());
                if (p != null) {
                    primaryProcessesByEmp.computeIfAbsent(a.employeeId(), k -> new ArrayList<>()).add(p);
                }
                primaryEmpsByProcess.computeIfAbsent(a.processId(), k -> new ArrayList<>()).add(a.employeeId());
            }
        }

        // Step 1: Build demand
        Map<Long, Map<LocalDate, Integer>> demand = demandCalculator.calculateDemand(input);

        // Initialize grid to WORKING / GENERATED
        Map<Long, Map<LocalDate, EntryStatus>> statusGrid = new LinkedHashMap<>();
        Map<Long, Map<LocalDate, EntrySource>> sourceGrid = new LinkedHashMap<>();
        for (EngineEmployee emp : activeEmployees) {
            Map<LocalDate, EntryStatus> st = new LinkedHashMap<>();
            Map<LocalDate, EntrySource> src = new LinkedHashMap<>();
            for (int d = 1; d <= daysInMonth; d++) {
                LocalDate date = ym.atDay(d);
                st.put(date, EntryStatus.WORKING);
                src.put(date, EntrySource.GENERATED);
            }
            statusGrid.put(emp.id(), st);
            sourceGrid.put(emp.id(), src);
        }

        // Step 2: Lock fixed entries (APPROVED LEAVE / COMP_OFF)
        for (EngineTimeOff to : input.timeOffs()) {
            if (to.status() != TimeOffStatus.APPROVED) continue;
            Map<LocalDate, EntryStatus> empSt = statusGrid.get(to.employeeId());
            Map<LocalDate, EntrySource> empSrc = sourceGrid.get(to.employeeId());
            if (empSt == null) continue;

            EntryStatus targetStatus = to.type() == TimeOffType.LEAVE ? EntryStatus.LEAVE : EntryStatus.COMP_OFF;
            for (LocalDate d = to.startDate(); !d.isAfter(to.endDate()); d = d.plusDays(1)) {
                if (d.getYear() == input.year() && d.getMonthValue() == input.month()) {
                    empSt.put(d, targetStatus);
                    empSrc.put(d, EntrySource.LOCKED);
                }
            }
        }

        // Step 3: Mark closed days (HOLIDAY or WEEKLY_OFF)
        for (EngineEmployee emp : activeEmployees) {
            List<EngineProcess> empProcs = primaryProcessesByEmp.getOrDefault(emp.id(), List.of());
            if (empProcs.isEmpty()) continue;

            for (int d = 1; d <= daysInMonth; d++) {
                LocalDate date = ym.atDay(d);
                if (sourceGrid.get(emp.id()).get(date) == EntrySource.LOCKED) continue;

                boolean anyOperating = false;
                boolean anyHoliday = false;
                for (EngineProcess p : empProcs) {
                    if (demand.getOrDefault(p.id(), Map.of()).getOrDefault(date, 0) > 0) {
                        anyOperating = true;
                        break;
                    }
                    if (demandCalculator.isHolidayForBrand(p.brandId(), date, input.holidays())) {
                        anyHoliday = true;
                    }
                }
                if (!anyOperating) {
                    statusGrid.get(emp.id()).put(date, anyHoliday ? EntryStatus.HOLIDAY : EntryStatus.WEEKLY_OFF);
                }
            }
        }

        // Step 4: Place weekly offs week by week (7-day blocks)
        Map<Long, EngineWeeklyOffRule> ruleMap = new HashMap<>();
        for (EngineWeeklyOffRule r : input.weeklyOffRules()) {
            ruleMap.put(r.employeeId(), r);
        }

        List<EngineEmployee> orderedEmployees = orderEmployeesMostConstrainedFirst(
                activeEmployees, primaryProcessesByEmp, primaryEmpsByProcess, brandMap
        );

        Map<Long, Integer> weekendOffsSoFar = new HashMap<>();
        for (EngineEmployee emp : activeEmployees) weekendOffsSoFar.put(emp.id(), 0);

        for (int weekStartDay = 1; weekStartDay <= daysInMonth; weekStartDay += 7) {
            int weekEndDay = Math.min(weekStartDay + 6, daysInMonth);
            int blockLen = weekEndDay - weekStartDay + 1;
            if (blockLen < 7) continue;

            for (EngineEmployee emp : orderedEmployees) {
                EngineWeeklyOffRule rule = ruleMap.getOrDefault(
                        emp.id(),
                        new EngineWeeklyOffRule(emp.id(), 1, List.of(), true)
                );
                int neededOffs = rule.offsPerWeek();

                int currentOffs = 0;
                for (int d = weekStartDay; d <= weekEndDay; d++) {
                    LocalDate date = ym.atDay(d);
                    EntryStatus st = statusGrid.get(emp.id()).get(date);
                    if (st == EntryStatus.WEEKLY_OFF || st == EntryStatus.HOLIDAY) {
                        currentOffs++;
                    }
                }

                while (currentOffs < neededOffs) {
                    LocalDate bestDay = null;
                    int bestScore = Integer.MIN_VALUE;

                    for (int d = weekStartDay; d <= weekEndDay; d++) {
                        LocalDate date = ym.atDay(d);
                        if (sourceGrid.get(emp.id()).get(date) == EntrySource.LOCKED) continue;
                        if (statusGrid.get(emp.id()).get(date) != EntryStatus.WORKING) continue;

                        int score = scoreCandidateOffDay(
                                emp, date, rule, primaryProcessesByEmp, allEmpsByProcess,
                                statusGrid, demand, weekendOffsSoFar
                        );
                        if (score > bestScore) {
                            bestScore = score;
                            bestDay = date;
                        }
                    }

                    if (bestDay == null) break;
                    statusGrid.get(emp.id()).put(bestDay, EntryStatus.WEEKLY_OFF);
                    if (bestDay.getDayOfWeek() == DayOfWeek.SUNDAY || bestDay.getDayOfWeek() == DayOfWeek.SATURDAY) {
                        weekendOffsSoFar.merge(emp.id(), 1, Integer::sum);
                    }
                    currentOffs++;
                }
            }
        }

        // Step 5: Repair pass
        for (int round = 0; round < MAX_REPAIR_ROUNDS; round++) {
            boolean repairedAny = false;
            for (EngineProcess process : input.processes()) {
                List<Long> assigned = allEmpsByProcess.getOrDefault(process.id(), List.of());
                for (int d = 1; d <= daysInMonth; d++) {
                    LocalDate date = ym.atDay(d);
                    int required = demand.getOrDefault(process.id(), Map.of()).getOrDefault(date, 0);
                    if (required <= 0) continue;

                    int actual = countWorking(assigned, date, statusGrid);
                    if (actual >= required) continue;

                    // Try Fix A: swap another assigned employee's GENERATED WEEKLY_OFF on `date` to another day in same week
                    if (trySwapOffToSurplusDay(assigned, date, ym, daysInMonth, primaryProcessesByEmp, allEmpsByProcess, statusGrid, sourceGrid, demand)) {
                        repairedAny = true;
                    }
                }
            }
            if (!repairedAny) break;
        }

        // Step 6: Validate and build output
        List<EngineEntry> entries = new ArrayList<>();
        for (EngineEmployee emp : activeEmployees) {
            for (int d = 1; d <= daysInMonth; d++) {
                LocalDate date = ym.atDay(d);
                entries.add(new EngineEntry(
                        emp.id(),
                        date,
                        statusGrid.get(emp.id()).get(date),
                        sourceGrid.get(emp.id()).get(date)
                ));
            }
        }

        List<EngineConflict> conflicts = validator.validate(input, statusGrid, demand);
        return new RosterOutput(entries, conflicts, demand);
    }

    private List<EngineEmployee> orderEmployeesMostConstrainedFirst(
            List<EngineEmployee> employees,
            Map<Long, List<EngineProcess>> primaryProcessesByEmp,
            Map<Long, List<Long>> primaryEmpsByProcess,
            Map<Long, EngineBrand> brandMap
    ) {
        List<EngineEmployee> sorted = new ArrayList<>(employees);
        sorted.sort((e1, e2) -> {
            int c1 = constraintScore(e1.id(), primaryProcessesByEmp, primaryEmpsByProcess, brandMap);
            int c2 = constraintScore(e2.id(), primaryProcessesByEmp, primaryEmpsByProcess, brandMap);
            int cmp = Integer.compare(c2, c1); // Higher constraint first
            return cmp != 0 ? cmp : Long.compare(e1.id(), e2.id());
        });
        return sorted;
    }

    private int constraintScore(
            Long empId,
            Map<Long, List<EngineProcess>> primaryProcessesByEmp,
            Map<Long, List<Long>> primaryEmpsByProcess,
            Map<Long, EngineBrand> brandMap
    ) {
        List<EngineProcess> procs = primaryProcessesByEmp.getOrDefault(empId, List.of());
        if (procs.isEmpty()) return 0;

        int score = procs.size() * 10;
        for (EngineProcess p : procs) {
            int peers = primaryEmpsByProcess.getOrDefault(p.id(), List.of()).size();
            if (peers == 1) score += 100;
            CalendarType cal = demandCalculator.effectiveCalendar(p, brandMap.get(p.brandId()));
            if (cal == CalendarType.ALL_365) score += 50;
        }
        return score;
    }

    private int scoreCandidateOffDay(
            EngineEmployee emp,
            LocalDate date,
            EngineWeeklyOffRule rule,
            Map<Long, List<EngineProcess>> primaryProcessesByEmp,
            Map<Long, List<Long>> allEmpsByProcess,
            Map<Long, Map<LocalDate, EntryStatus>> statusGrid,
            Map<Long, Map<LocalDate, Integer>> demand,
            Map<Long, Integer> weekendOffsSoFar
    ) {
        int score = 0;
        if (rule.preferredDays().contains(date.getDayOfWeek())) {
            score += 100;
        }

        List<EngineProcess> procs = primaryProcessesByEmp.getOrDefault(emp.id(), List.of());
        int minSurplus = Integer.MAX_VALUE;
        for (EngineProcess p : procs) {
            int required = demand.getOrDefault(p.id(), Map.of()).getOrDefault(date, 0);
            int actual = countWorking(allEmpsByProcess.getOrDefault(p.id(), List.of()), date, statusGrid);
            if (required > 0 && (actual - 1) < required) {
                score -= 1000; // Mandatory coverage outweighs preferences
            } else if (required > 0) {
                minSurplus = Math.min(minSurplus, (actual - 1) - required);
            }
        }
        if (minSurplus != Integer.MAX_VALUE && minSurplus > 0) {
            score += minSurplus * 10;
        }

        if (date.getDayOfWeek() == DayOfWeek.SUNDAY || date.getDayOfWeek() == DayOfWeek.SATURDAY) {
            int avgWeekend = (int) weekendOffsSoFar.values().stream().mapToInt(Integer::intValue).average().orElse(0);
            if (weekendOffsSoFar.getOrDefault(emp.id(), 0) <= avgWeekend) {
                score += 15;
            }
        }
        return score;
    }

    private boolean trySwapOffToSurplusDay(
            List<Long> assigned,
            LocalDate gapDate,
            YearMonth ym,
            int daysInMonth,
            Map<Long, List<EngineProcess>> primaryProcessesByEmp,
            Map<Long, List<Long>> allEmpsByProcess,
            Map<Long, Map<LocalDate, EntryStatus>> statusGrid,
            Map<Long, Map<LocalDate, EntrySource>> sourceGrid,
            Map<Long, Map<LocalDate, Integer>> demand
    ) {
        int weekStartDay = ((gapDate.getDayOfMonth() - 1) / 7) * 7 + 1;
        int weekEndDay = Math.min(weekStartDay + 6, daysInMonth);

        for (Long empId : assigned) {
            if (statusGrid.getOrDefault(empId, Map.of()).get(gapDate) != EntryStatus.WEEKLY_OFF) continue;
            if (sourceGrid.getOrDefault(empId, Map.of()).get(gapDate) != EntrySource.GENERATED) continue;

            // Find a safe day in the same week to move this employee's WEEKLY_OFF to
            for (int d = weekStartDay; d <= weekEndDay; d++) {
                LocalDate altDate = ym.atDay(d);
                if (altDate.equals(gapDate)) continue;
                if (statusGrid.get(empId).get(altDate) != EntryStatus.WORKING) continue;
                if (sourceGrid.get(empId).get(altDate) != EntrySource.GENERATED) continue;

                boolean safeToTakeOff = true;
                for (EngineProcess p : primaryProcessesByEmp.getOrDefault(empId, List.of())) {
                    int req = demand.getOrDefault(p.id(), Map.of()).getOrDefault(altDate, 0);
                    int act = countWorking(allEmpsByProcess.getOrDefault(p.id(), List.of()), altDate, statusGrid);
                    if (req > 0 && (act - 1) < req) {
                        safeToTakeOff = false;
                        break;
                    }
                }
                if (safeToTakeOff) {
                    statusGrid.get(empId).put(gapDate, EntryStatus.WORKING);
                    statusGrid.get(empId).put(altDate, EntryStatus.WEEKLY_OFF);
                    return true;
                }
            }
        }
        return false;
    }

    private int countWorking(List<Long> empIds, LocalDate date, Map<Long, Map<LocalDate, EntryStatus>> statusGrid) {
        int count = 0;
        for (Long empId : empIds) {
            if (statusGrid.getOrDefault(empId, Map.of()).get(date) == EntryStatus.WORKING) {
                count++;
            }
        }
        return count;
    }
}
