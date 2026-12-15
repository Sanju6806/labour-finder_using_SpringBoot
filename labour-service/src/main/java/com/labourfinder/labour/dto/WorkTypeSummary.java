package com.labourfinder.labour.dto;

import com.labourfinder.labour.entity.WorkType;

/** Number of labours of one work type in the searched area, e.g. PLUMBER = 5. */
public record WorkTypeSummary(WorkType workType, String label, long count) {
}
