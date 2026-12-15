package com.labourfinder.labour.entity;

public enum PriceUnit {
    PER_HOUR("per hour"),
    PER_DAY("per day"),
    PER_JOB("per job");

    private final String label;

    PriceUnit(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
