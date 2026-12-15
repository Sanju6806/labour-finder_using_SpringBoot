package com.labourfinder.labour.entity;

public enum WorkType {
    CARPENTER("Carpenter"),
    PLUMBER("Plumber"),
    ELECTRICIAN("Electrician"),
    PAINTER("Painter"),
    MASON("Mason"),
    WELDER("Welder"),
    MECHANIC("Mechanic"),
    AC_TECHNICIAN("AC Technician"),
    CLEANER("House Cleaner"),
    GARDENER("Gardener"),
    PACKER_MOVER("Packer and Mover"),
    DRIVER("Driver");

    private final String label;

    WorkType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
