package com.rooster.engine;

import com.rooster.engine.model.*;
import com.rooster.engine.model.RosterInput.*;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SchedulingEngineTest {

    private final DemandCalculator demandCalculator = new DemandCalculator();
    private final DefaultRosterGenerator generator = new DefaultRosterGenerator();
    private final RosterValidator validator = new RosterValidator(new SuggestionEngine());

    @Test
    void demandCalculationForEachCalendarType() {
        List<EngineBrand> brands = List.of(
                new EngineBrand(1L, "B365", CalendarType.ALL_365),
                new EngineBrand(2L, "BDaily", CalendarType.DAILY_EXCEPT_HOLIDAYS),
                new EngineBrand(3L, "BSunOff", CalendarType.SUNDAYS_AND_HOLIDAYS_OFF)
        );
        List<EngineProcess> processes = List.of(
                new EngineProcess(1L, 1L, "CS", null, 1),
                new EngineProcess(2L, 2L, "CS", null, 1),
                new EngineProcess(3L, 3L, "CS", null, 1)
        );
        // 2026-12-06 is Sunday, 2026-12-25 is Friday (holiday)
        List<EngineHoliday> holidays = List.of(
                new EngineHoliday(LocalDate.of(2026, 12, 25), "Christmas", true, Set.of())
        );
        List<EngineDayRule> rules = List.of(
                new EngineDayRule(1L, DayOfWeek.MONDAY, null, 2)
        );

        RosterInput input = new RosterInput(
                2026, 12, List.of(), brands, processes, rules, List.of(), holidays, List.of(), List.of()
        );
        Map<Long, Map<LocalDate, Integer>> demand = demandCalculator.calculateDemand(input);

        LocalDate sunday = LocalDate.of(2026, 12, 6);
        LocalDate monday = LocalDate.of(2026, 12, 7);
        LocalDate holiday = LocalDate.of(2026, 12, 25);

        assertEquals(1, demand.get(1L).get(sunday));
        assertEquals(2, demand.get(1L).get(monday)); // Monday day rule
        assertEquals(1, demand.get(1L).get(holiday)); // ALL_365 operates on holiday

        assertEquals(1, demand.get(2L).get(sunday));
        assertEquals(0, demand.get(2L).get(holiday)); // DAILY_EXCEPT_HOLIDAYS closed

        assertEquals(0, demand.get(3L).get(sunday)); // SUNDAYS_AND_HOLIDAYS_OFF closed on Sunday
        assertEquals(0, demand.get(3L).get(holiday));
    }

    @Test
    void publicHolidayApplyingToOnlySomeBrands() {
        List<EngineBrand> brands = List.of(
                new EngineBrand(1L, "BrandA", CalendarType.DAILY_EXCEPT_HOLIDAYS),
                new EngineBrand(2L, "BrandB", CalendarType.DAILY_EXCEPT_HOLIDAYS)
        );
        List<EngineProcess> processes = List.of(
                new EngineProcess(1L, 1L, "CS", null, 1),
                new EngineProcess(2L, 2L, "CS", null, 1)
        );
        LocalDate boxingDay = LocalDate.of(2026, 12, 26);
        List<EngineHoliday> holidays = List.of(
                new EngineHoliday(boxingDay, "Regional Holiday", false, Set.of(1L))
        );

        RosterInput input = new RosterInput(
                2026, 12, List.of(), brands, processes, List.of(), List.of(), holidays, List.of(), List.of()
        );
        Map<Long, Map<LocalDate, Integer>> demand = demandCalculator.calculateDemand(input);

        assertEquals(0, demand.get(1L).get(boxingDay));
        assertEquals(1, demand.get(2L).get(boxingDay));
    }

    @Test
    void singleEmployeeOn365DayBrandWithWeeklyOffProducesFlaggedGap() {
        RosterInput input = new RosterInput(
                2026, 12,
                List.of(new EngineEmployee(1L, "Solo", 1L, "Specialist", true)),
                List.of(new EngineBrand(1L, "Solo365", CalendarType.ALL_365)),
                List.of(new EngineProcess(1L, 1L, "CS", null, 1)),
                List.of(),
                List.of(new EngineAssignment(1L, 1L, false)),
                List.of(),
                List.of(new EngineWeeklyOffRule(1L, 1, List.of(DayOfWeek.SUNDAY), true)),
                List.of()
        );

        RosterOutput output = generator.generate(input);
        long singleResourceGaps = output.conflicts().stream()
                .filter(c -> c.severity() == ConflictSeverity.MANDATORY)
                .filter(c -> c.type() == ConflictType.SINGLE_RESOURCE_UNAVAILABLE)
                .count();

        assertTrue(singleResourceGaps >= 4, "Expected at least 4 weekly-off gaps in 4 full weeks");
    }

    @Test
    void threeEmployeeBrandKeepsCoverageAfterOneLeave() {
        List<EngineEmployee> emps = List.of(
                new EngineEmployee(1L, "E1", 1L, "Spec", true),
                new EngineEmployee(2L, "E2", 1L, "Spec", true),
                new EngineEmployee(3L, "E3", 1L, "Spec", true)
        );
        LocalDate leaveDay = LocalDate.of(2026, 12, 10);
        RosterInput input = new RosterInput(
                2026, 12,
                emps,
                List.of(new EngineBrand(1L, "Multi3", CalendarType.ALL_365)),
                List.of(new EngineProcess(1L, 1L, "CS", null, 2)),
                List.of(),
                List.of(
                        new EngineAssignment(1L, 1L, false),
                        new EngineAssignment(2L, 1L, false),
                        new EngineAssignment(3L, 1L, false)
                ),
                List.of(),
                List.of(
                        new EngineWeeklyOffRule(1L, 1, List.of(), true),
                        new EngineWeeklyOffRule(2L, 1, List.of(), true),
                        new EngineWeeklyOffRule(3L, 1, List.of(), true)
                ),
                List.of(new EngineTimeOff(1L, leaveDay, leaveDay, TimeOffType.LEAVE, TimeOffStatus.APPROVED))
        );

        RosterOutput output = generator.generate(input);
        long workingOnLeaveDay = output.entries().stream()
                .filter(e -> e.date().equals(leaveDay) && e.status() == EntryStatus.WORKING)
                .count();

        assertEquals(2, workingOnLeaveDay);
        assertTrue(output.conflicts().stream().noneMatch(c ->
                c.date() != null && c.date().equals(leaveDay) && c.severity() == ConflictSeverity.MANDATORY));
    }

    @Test
    void lockedLeaveIsNeverOverwrittenByGenerator() {
        LocalDate leaveDay = LocalDate.of(2026, 12, 15);
        RosterInput input = new RosterInput(
                2026, 12,
                List.of(new EngineEmployee(1L, "E1", 1L, "Spec", true)),
                List.of(new EngineBrand(1L, "B1", CalendarType.ALL_365)),
                List.of(new EngineProcess(1L, 1L, "CS", null, 1)),
                List.of(),
                List.of(new EngineAssignment(1L, 1L, false)),
                List.of(),
                List.of(new EngineWeeklyOffRule(1L, 1, List.of(), true)),
                List.of(new EngineTimeOff(1L, leaveDay, leaveDay, TimeOffType.LEAVE, TimeOffStatus.APPROVED))
        );

        RosterOutput output = generator.generate(input);
        EngineEntry entry = output.entries().stream()
                .filter(e -> e.employeeId().equals(1L) && e.date().equals(leaveDay))
                .findFirst()
                .orElseThrow();

        assertEquals(EntryStatus.LEAVE, entry.status());
        assertEquals(EntrySource.LOCKED, entry.source());
    }

    @Test
    void manualEditCreatingGapReturnsMandatoryConflict() {
        RosterInput input = new RosterInput(
                2026, 12,
                List.of(new EngineEmployee(1L, "Solo", 1L, "Spec", true)),
                List.of(new EngineBrand(1L, "DailyBrand", CalendarType.DAILY_EXCEPT_HOLIDAYS)),
                List.of(new EngineProcess(1L, 1L, "CS", null, 1)),
                List.of(),
                List.of(new EngineAssignment(1L, 1L, false)),
                List.of(),
                List.of(new EngineWeeklyOffRule(1L, 0, List.of(), false)),
                List.of()
        );

        RosterOutput output = generator.generate(input);
        Map<Long, Map<LocalDate, EntryStatus>> grid = new HashMap<>();
        Map<LocalDate, EntryStatus> empGrid = new HashMap<>();
        for (EngineEntry e : output.entries()) {
            empGrid.put(e.date(), e.status());
        }
        LocalDate editDate = LocalDate.of(2026, 12, 10);
        empGrid.put(editDate, EntryStatus.WEEKLY_OFF);
        grid.put(1L, empGrid);

        List<EngineConflict> conflicts = validator.validate(input, grid, output.requiredStaffByProcessDate());
        assertTrue(conflicts.stream().anyMatch(c ->
                c.severity() == ConflictSeverity.MANDATORY &&
                editDate.equals(c.date()) &&
                c.type() == ConflictType.SINGLE_RESOURCE_UNAVAILABLE));
    }

    @Test
    void sameInputAlwaysGivesSameRosterDeterministic() {
        RosterInput input = new RosterInput(
                2026, 12,
                List.of(
                        new EngineEmployee(1L, "A", 1L, "Spec", true),
                        new EngineEmployee(2L, "B", 1L, "Spec", true)
                ),
                List.of(new EngineBrand(1L, "B1", CalendarType.ALL_365)),
                List.of(new EngineProcess(1L, 1L, "CS", null, 1)),
                List.of(),
                List.of(
                        new EngineAssignment(1L, 1L, false),
                        new EngineAssignment(2L, 1L, false)
                ),
                List.of(),
                List.of(
                        new EngineWeeklyOffRule(1L, 1, List.of(DayOfWeek.SUNDAY), true),
                        new EngineWeeklyOffRule(2L, 1, List.of(DayOfWeek.SUNDAY), true)
                ),
                List.of()
        );

        RosterOutput run1 = generator.generate(input);
        RosterOutput run2 = generator.generate(input);

        assertEquals(run1.entries(), run2.entries());
        assertEquals(run1.conflicts().size(), run2.conflicts().size());
    }
}
