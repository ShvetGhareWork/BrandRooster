package com.rooster.engine.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record RosterOutput(
        List<EngineEntry> entries,
        List<EngineConflict> conflicts,
        Map<Long, Map<LocalDate, Integer>> requiredStaffByProcessDate
) {}
