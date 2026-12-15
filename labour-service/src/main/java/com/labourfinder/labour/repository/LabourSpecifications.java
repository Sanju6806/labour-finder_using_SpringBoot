package com.labourfinder.labour.repository;

import com.labourfinder.labour.entity.Labour;
import com.labourfinder.labour.entity.WorkType;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

/** Composable filters for GET /api/labours. Each returns null when its input is absent (ignored by Spring Data). */
public final class LabourSpecifications {

    private LabourSpecifications() {
    }

    public static Specification<Labour> cityEquals(String city) {
        return city == null || city.isBlank() ? null
                : (root, q, cb) -> cb.equal(cb.lower(root.get("city")), city.trim().toLowerCase());
    }

    public static Specification<Labour> workTypeEquals(WorkType workType) {
        return workType == null ? null : (root, q, cb) -> cb.equal(root.get("workType"), workType);
    }

    public static Specification<Labour> availableEquals(Boolean available) {
        return available == null ? null : (root, q, cb) -> cb.equal(root.get("available"), available);
    }

    /** Labour whose price range overlaps the requested [min, max] budget. */
    public static Specification<Labour> priceOverlaps(BigDecimal min, BigDecimal max) {
        return (root, q, cb) -> {
            if (min == null && max == null) {
                return null;
            }
            if (min == null) {
                return cb.lessThanOrEqualTo(root.get("minPrice"), max);
            }
            if (max == null) {
                return cb.greaterThanOrEqualTo(root.get("maxPrice"), min);
            }
            return cb.and(cb.lessThanOrEqualTo(root.get("minPrice"), max),
                    cb.greaterThanOrEqualTo(root.get("maxPrice"), min));
        };
    }

    /** Free-text match on name, area and skills. */
    public static Specification<Labour> textMatches(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String like = "%" + text.trim().toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, q, cb) -> cb.or(
                cb.like(cb.lower(root.get("fullName")), like, '\\'),
                cb.like(cb.lower(root.get("area")), like, '\\'),
                cb.like(cb.lower(root.get("skills")), like, '\\'));
    }
}
