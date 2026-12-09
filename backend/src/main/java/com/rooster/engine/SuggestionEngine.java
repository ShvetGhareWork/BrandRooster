package com.rooster.engine;

import com.rooster.engine.model.EntryStatus;
import com.rooster.engine.model.RosterInput;
import com.rooster.engine.model.RosterInput.*;
import com.rooster.engine.model.SuggestedFix;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

public class SuggestionEngine {

    private static final int MAX_WEEKLY_WORKING_DAYS = 6;

    public List<SuggestedFix> suggestFixes(
            RosterInput input,
            Map<Long, Map<LocalDate, EntryStatus>> grid,
            Map<Long, Map<LocalDate, Integer>> demand,
            Long processId,
            LocalDate date
    ) {
        YearMonth ym = YearMonth.of(input.year(), input.month());
        int weekStartDay = ((date.getDayOfMonth() - 1) / 7) * 7 + 1;
        int weekEndDay = Math.min(weekStartDay + 6, ym.lengthOfMonth());
        LocalDate weekStart = ym.atDay(weekStartDay);
        LocalDate weekEnd = ym.atDay(weekEndDay);

        Set<Long> primaryPods = new HashSet<>();
        Set<Long> backupEmpIds = new HashSet<>();
        Set<Long> primaryEmpIds = new HashSet<>();

        Map<Long, EngineEmployee> empMap = new HashMap<>();
        for (EngineEmployee e : input.employees()) {
            empMap.put(e.id(), e);
        }

        for (EngineAssignment a : input.assignments()) {
            if (a.processId().equals(processId)) {
                if (a.isBackup()) {
                    backupEmpIds.add(a.employeeId());
                } else {
                    primaryEmpIds.add(a.employeeId());
                    EngineEmployee emp = empMap.get(a.employeeId());
                    if (emp != null && emp.podId() != null) {
                        primaryPods.add(emp.podId());
                    }
                }
            }
        }

        // Map employee -> assigned processes to check surplus
        Map<Long, List<Long>> empProcesses = new HashMap<>();
        for (EngineAssignment a : input.assignments()) {
            if (!a.isBackup()) {
                empProcesses.computeIfAbsent(a.employeeId(), k -> new ArrayList<>()).add(a.processId());
            }
        }

        List<Candidate> candidates = new ArrayList<>();
        for (EngineEmployee emp : input.employees()) {
            if (!emp.active()) continue;

            Map<LocalDate, EntryStatus> empGrid = grid.getOrDefault(emp.id(), Map.of());
            EntryStatus statusOnDate = empGrid.getOrDefault(date, EntryStatus.WORKING);

            // Cannot suggest someone on LEAVE or COMP_OFF
            if (statusOnDate == EntryStatus.LEAVE || statusOnDate == EntryStatus.COMP_OFF) {
                continue;
            }
            // Already working on this process
            if (primaryEmpIds.contains(emp.id()) && statusOnDate == EntryStatus.WORKING) {
                continue;
            }

            boolean isBackup = backupEmpIds.contains(emp.id());
            boolean isMovableOff = statusOnDate == EntryStatus.WEEKLY_OFF;
            boolean isWorkingElsewhere = statusOnDate == EntryStatus.WORKING && !primaryEmpIds.contains(emp.id());

            if (!isBackup && !isMovableOff && !isWorkingElsewhere) {
                continue;
            }

            int weeklyWorking = countWorkingDays(empGrid, weekStart, weekEnd);
            if (statusOnDate != EntryStatus.WORKING && weeklyWorking >= MAX_WEEKLY_WORKING_DAYS) {
                continue;
            }

            boolean samePod = emp.podId() != null && primaryPods.contains(emp.podId());
            String reason = buildReason(isBackup, samePod, weeklyWorking, statusOnDate);
            candidates.add(new Candidate(emp, isBackup, samePod, weeklyWorking, statusOnDate, reason));
        }

        candidates.sort(Comparator
                .comparing(Candidate::isBackup).reversed()
                .thenComparing(Candidate::samePod).reversed()
                .thenComparingInt(Candidate::weeklyWorking)
                .thenComparingLong(c -> c.emp().id()));

        List<SuggestedFix> result = new ArrayList<>();
        for (int i = 0; i < Math.min(3, candidates.size()); i++) {
            Candidate c = candidates.get(i);
            result.add(new SuggestedFix(
                    c.emp().id(),
                    c.emp().name(),
                    c.isBackup(),
                    c.samePod(),
                    c.weeklyWorking(),
                    c.status().getShortLabel(),
                    c.reason()
            ));
        }
        return result;
    }

    private int countWorkingDays(Map<LocalDate, EntryStatus> empGrid, LocalDate start, LocalDate end) {
        int count = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (empGrid.get(d) == EntryStatus.WORKING) {
                count++;
            }
        }
        return count;
    }

    private String buildReason(boolean isBackup, boolean samePod, int weeklyWorking, EntryStatus status) {
        List<String> parts = new ArrayList<>();
        if (isBackup) parts.add("Designated backup");
        if (samePod) parts.add("Same pod");
        if (status == EntryStatus.WEEKLY_OFF) parts.add("On movable weekly off");
        parts.add(weeklyWorking + " working days this week");
        return String.join(" • ", parts);
    }

    private record Candidate(
            EngineEmployee emp,
            boolean isBackup,
            boolean samePod,
            int weeklyWorking,
            EntryStatus status,
            String reason
    ) {}
}
