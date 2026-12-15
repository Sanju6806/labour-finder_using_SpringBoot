package com.labourfinder.labour.dto;

import com.labourfinder.labour.entity.WorkType;

public record WorkTypeInfo(WorkType code, String label) {
    public static WorkTypeInfo from(WorkType type) {
        return new WorkTypeInfo(type, type.getLabel());
    }
}
