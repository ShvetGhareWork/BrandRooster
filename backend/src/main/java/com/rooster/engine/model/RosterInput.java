package com.rooster.engine.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public record RosterInput(
        int year,
        int month,
        List<EngineEmployee> employees,
        List<EngineBrand> brands,
        List<EngineProcess> processes,
        List<EngineDayRule> dayRules,
        List<EngineAssignment> assignments,
        List<EngineHoliday> holidays,
        List<EngineWeeklyOffRule> weeklyOffRules,
        List<EngineTimeOff> timeOffs
) {
    public record EngineEmployee(Long id, String name, Long podId, String role, boolean active) {}
    public record EngineBrand(Long id, String name, CalendarType calendarType) {}
    public record EngineProcess(Long id, Long brandId, String name, CalendarType calendarType, int defaultMinStaff) {}
    public record EngineDayRule(Long processId, DayOfWeek weekday, LocalDate specificDate, int minStaff) {}
    public record EngineAssignment(Long employeeId, Long processId, boolean isBackup) {}
    public record EngineHoliday(LocalDate date, String name, boolean appliesToAll, Set<Long> brandIds) {}
    public record EngineWeeklyOffRule(Long employeeId, int offsPerWeek, List<DayOfWeek> preferredDays, boolean isMandatory) {}
    public record EngineTimeOff(Long employeeId, LocalDate startDate, LocalDate endDate, TimeOffType type, TimeOffStatus status) {}
}
