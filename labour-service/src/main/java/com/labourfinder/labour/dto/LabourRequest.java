package com.labourfinder.labour.dto;

import com.labourfinder.labour.entity.PriceUnit;
import com.labourfinder.labour.entity.WorkType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** Payload for registering (POST) or updating (PUT) a labour profile. */
public record LabourRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Pattern(regexp = "^[+0-9][0-9 -]{6,18}$", message = "must be a valid phone number") String phone,
        @NotBlank @Email @Size(max = 150) String email,
        @NotNull WorkType workType,
        @NotNull @Min(0) @Max(60) Integer experienceYears,
        @NotNull @DecimalMin("0.0") BigDecimal minPrice,
        @NotNull @DecimalMin("0.0") BigDecimal maxPrice,
        @NotNull PriceUnit priceUnit,
        @NotBlank @Size(max = 80) String city,
        @Size(max = 100) String area,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Size(max = 15) List<@NotBlank @Size(max = 30) String> skills,
        @Size(max = 1000) String bio
) {
    @AssertTrue(message = "maxPrice must be greater than or equal to minPrice")
    public boolean isPriceRangeValid() {
        return minPrice == null || maxPrice == null || maxPrice.compareTo(minPrice) >= 0;
    }
}
