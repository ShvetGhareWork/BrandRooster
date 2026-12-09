package com.rooster.engine.model;

import java.time.LocalDate;

public record EngineEntry(
        Long employeeId,
        LocalDate date,
        EntryStatus status,
        EntrySource source
) {}
