package com.rooster.engine.model;

import java.time.LocalDate;
import java.util.List;

public record EngineConflict(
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
