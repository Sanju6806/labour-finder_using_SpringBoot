package com.labourfinder.user.client;

import java.math.BigDecimal;

/**
 * Subset of labour-service's LabourResponse that user-service cares about.
 * Unknown JSON fields are ignored (Spring Boot default), so labour-service can evolve freely.
 */
public record LabourProfile(
        Long id,
        String workType,
        String workTypeLabel,
        Integer experienceYears,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String priceUnit,
        String city,
        Boolean available,
        Double rating
) {
}
