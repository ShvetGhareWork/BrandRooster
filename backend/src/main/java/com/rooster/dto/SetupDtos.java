package com.rooster.dto;

import com.rooster.engine.model.CalendarType;
import com.rooster.engine.model.TimeOffStatus;
import com.rooster.engine.model.TimeOffType;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class SetupDtos {

    public record PodDto(Long id, @NotBlank String name, Long leadEmployeeId, String leadEmployeeName) {}
    public record PodRequest(@NotBlank @Size(max = 120) String name, Long leadEmployeeId) {}

    public record EmployeeDto(Long id, @NotBlank String name, @Email @NotBlank String email, Long podId, String podName, @NotBlank String role, boolean active) {}
    public record EmployeeRequest(@NotBlank @Size(max = 150) String name, @Email @NotBlank @Size(max = 180) String email, Long podId, @NotBlank @Size(max = 100) String role, boolean active) {}

    public record BrandDto(Long id, @NotBlank String name, @NotNull CalendarType calendarType, String notes) {}
    public record BrandRequest(@NotBlank @Size(max = 150) String name, @NotNull CalendarType calendarType, @Size(max = 2000) String notes) {}

    public record ProcessDto(Long id, @NotNull Long brandId, String brandName, @NotBlank String name, CalendarType calendarType, CalendarType effectiveCalendarType, @Min(0) int defaultMinStaff) {}
    public record ProcessRequest(@NotNull Long brandId, @NotBlank @Size(max = 80) String name, CalendarType calendarType, @Min(0) @Max(500) int defaultMinStaff) {}

    public record ProcessDayRuleDto(Long id, @NotNull Long processId, String weekday, LocalDate specificDate, @Min(0) int minStaff) {}
    public record ProcessDayRuleRequest(@NotNull Long processId, String weekday, LocalDate specificDate, @Min(0) int minStaff) {}

    public record AssignmentDto(Long id, @NotNull Long employeeId, String employeeName, @NotNull Long processId, String processName, Long brandId, String brandName, boolean isBackup) {}
    public record AssignmentRequest(@NotNull Long employeeId, @NotNull Long processId, boolean isBackup) {}

    public record PublicHolidayDto(Long id, @NotNull LocalDate date, @NotBlank String name, boolean appliesToAll, Set<Long> brandIds) {}
    public record PublicHolidayRequest(@NotNull LocalDate date, @NotBlank @Size(max = 150) String name, boolean appliesToAll, Set<Long> brandIds) {}

    public record WeeklyOffRuleDto(Long id, @NotNull Long employeeId, String employeeName, @Min(0) @Max(7) int offsPerWeek, List<String> preferredDays, boolean isMandatory) {}
    public record WeeklyOffRuleRequest(@NotNull Long employeeId, @Min(0) @Max(7) int offsPerWeek, List<String> preferredDays, boolean isMandatory) {}

    public record TimeOffDto(Long id, @NotNull Long employeeId, String employeeName, @NotNull LocalDate startDate, @NotNull LocalDate endDate, @NotNull TimeOffType type, @NotNull TimeOffStatus status, String reason) {}
    public record TimeOffRequest(@NotNull Long employeeId, @NotNull LocalDate startDate, @NotNull LocalDate endDate, @NotNull TimeOffType type, @NotNull TimeOffStatus status, @Size(max = 500) String reason) {}
}
