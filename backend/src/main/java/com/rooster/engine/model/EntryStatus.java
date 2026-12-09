package com.rooster.engine.model;

public enum EntryStatus {
    WORKING("W"),
    WEEKLY_OFF("WO"),
    HOLIDAY("PH"),
    LEAVE("L"),
    COMP_OFF("CO");

    private final String shortLabel;

    EntryStatus(String shortLabel) {
        this.shortLabel = shortLabel;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public boolean isOffOrUnavailable() {
        return this != WORKING;
    }
}
