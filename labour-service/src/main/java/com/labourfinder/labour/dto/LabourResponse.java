package com.labourfinder.labour.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.labourfinder.labour.entity.Labour;
import com.labourfinder.labour.entity.PriceUnit;
import com.labourfinder.labour.entity.WorkType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * @param distanceKm distance from the searcher's location; only present on location-based searches
 */
public record LabourResponse(
        Long id,
        Long userId,
        String fullName,
        String phone,
        String email,
        WorkType workType,
        String workTypeLabel,
        Integer experienceYears,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        PriceUnit priceUnit,
        String priceUnitLabel,
        String city,
        String area,
        Double latitude,
        Double longitude,
        List<String> skills,
        String bio,
        Double rating,
        Integer jobsCompleted,
        Boolean available,
        @JsonInclude(JsonInclude.Include.NON_NULL) Double distanceKm,
        Instant createdAt
) {
    public static LabourResponse from(Labour l) {
        return from(l, null);
    }

    public static LabourResponse from(Labour l, Double distanceKm) {
        List<String> skills = l.getSkills() == null || l.getSkills().isBlank() ? List.of()
                : Arrays.stream(l.getSkills().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new LabourResponse(l.getId(), l.getUserId(), l.getFullName(), l.getPhone(), l.getEmail(),
                l.getWorkType(), l.getWorkType().getLabel(), l.getExperienceYears(),
                l.getMinPrice(), l.getMaxPrice(), l.getPriceUnit(), l.getPriceUnit().getLabel(),
                l.getCity(), l.getArea(), l.getLatitude(), l.getLongitude(), skills, l.getBio(),
                l.getRating(), l.getJobsCompleted(), l.getAvailable(),
                distanceKm == null ? null : Math.round(distanceKm * 10.0) / 10.0,
                l.getCreatedAt());
    }
}
