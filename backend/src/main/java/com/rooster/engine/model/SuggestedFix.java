package com.rooster.engine.model;

public record SuggestedFix(
        Long employeeId,
        String employeeName,
        boolean isBackup,
        boolean samePod,
        int weeklyWorkingDays,
        String currentStatus,
        String reason
) {}
