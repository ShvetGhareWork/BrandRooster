package com.rooster.dto;

import com.rooster.engine.model.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public class RosterDtos {

    public record GenerateRosterRequest(@Min(2020) @Max(2100) int year, @Min(1) @Max(12) int month) {}

    public record RosterSummaryDto(
            Long id,
            int year,
            int month,
            RosterStatus status,
            OffsetDateTime generatedAt,
            String overrideReason,
            int mandatoryConflictCount,
            int preferenceWarningCount
    ) {}

    public record RosterEntryDto(
            Long id,
            Long employeeId,
            String employeeName,
            Long podId,
            String podName,
            LocalDate date,
            EntryStatus status,
            EntrySource source
    ) {}

    public record ConflictDto(
            Long id,
            ConflictSeverity severity,
            ConflictType type,
            Long brandId,
            String brandName,
            Long processId,
            String processName,
            Long employeeId,
            String employeeName,
            LocalDate date,
            String message,
            List<SuggestedFix> suggestedFixes
    ) {}

    public record ProcessCoverageDayDto(
            Long processId,
            String processName,
            Long brandId,
            String brandName,
            LocalDate date,
            int required,
            int actual,
            boolean hasGap
    ) {}

    public record RosterDetailDto(
            RosterSummaryDto roster,
            List<RosterEntryDto> entries,
            List<ConflictDto> conflicts,
            List<ProcessCoverageDayDto> coverage
    ) {}

    public record EditEntryRequest(
            @NotNull Long employeeId,
            @NotNull LocalDate date,
            @NotNull EntryStatus status,
            @Size(max = 500) String reason
    ) {}

    public record EditEntryPreviewDto(
            Long employeeId,
            String employeeName,
            LocalDate date,
            EntryStatus currentStatus,
            EntryStatus proposedStatus,
            List<ProcessCoverageDayDto> beforeCoverage,
            List<ProcessCoverageDayDto> afterCoverage,
            List<ConflictDto> newConflicts
    ) {}

    public record ChangeRequest(
            @NotNull Long employeeId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotNull EntryStatus targetStatus,
            @Size(max = 500) String reason,
            Long coverEmployeeId
    ) {}

    public record ImpactedProcessDto(
            Long brandId,
            String brandName,
            Long processId,
            String processName,
            LocalDate date,
            int required,
            int beforeActual,
            int afterActual,
            List<SuggestedFix> suggestedFixes
    ) {}

    public record ChangePreviewDto(
            Long employeeId,
            String employeeName,
            LocalDate startDate,
            LocalDate endDate,
            EntryStatus targetStatus,
            List<ImpactedProcessDto> impacts,
            boolean hasGaps
    ) {}

    public record ChangeLogDto(
            Long id,
            Long rosterId,
            String who,
            String what,
            String before,
            String after,
            OffsetDateTime createdAt
    ) {}

    public record PublishRequest(@Size(max = 500) String overrideReason) {}

    public record DashboardDto(
            RosterSummaryDto roster,
            int totalEmployees,
            int totalBrands,
            int totalProcesses,
            int mandatoryConflicts,
            int preferenceWarnings,
            int totalOperatingProcessDays,
            int coveredProcessDays,
            double coveragePercent,
            List<ConflictDto> topConflicts
    ) {}
}
