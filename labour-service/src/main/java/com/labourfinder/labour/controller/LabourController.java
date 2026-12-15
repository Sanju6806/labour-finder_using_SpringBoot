package com.labourfinder.labour.controller;

import com.labourfinder.labour.dto.AvailabilityRequest;
import com.labourfinder.labour.dto.LabourRequest;
import com.labourfinder.labour.dto.LabourResponse;
import com.labourfinder.labour.dto.PageResponse;
import com.labourfinder.labour.dto.WorkTypeInfo;
import com.labourfinder.labour.dto.WorkTypeSummary;
import com.labourfinder.labour.entity.WorkType;
import com.labourfinder.labour.service.LabourService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/labours")
@Validated
@Tag(name = "Labours", description = "Labour profiles, work types and nearby search")
public class LabourController {

    private final LabourService service;

    public LabourController(LabourService service) {
        this.service = service;
    }

    // ------------------------------------------------------------------ reads

    @GetMapping
    @Operation(summary = "Search labours with optional filters, paged")
    public PageResponse<LabourResponse> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) WorkType workType,
            @RequestParam(required = false) Boolean available,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "rating", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(new LabourService.SearchCriteria(city, workType, available, minPrice, maxPrice, q),
                pageable);
    }

    @GetMapping("/{id:\\d+}")
    @Operation(summary = "Get one labour by id")
    public LabourResponse get(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/by-user/{userId}")
    @Operation(summary = "Get the labour profile linked to a user-service account")
    public LabourResponse getByUser(@PathVariable Long userId) {
        return service.getByUserId(userId);
    }

    @GetMapping("/nearby")
    @Operation(summary = "Labours near a location, nearest first")
    public List<LabourResponse> nearby(
            @RequestParam @DecimalMin("-90.0") @DecimalMax("90.0") double lat,
            @RequestParam @DecimalMin("-180.0") @DecimalMax("180.0") double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) WorkType workType) {
        return service.nearby(lat, lng, radiusKm, workType);
    }

    @GetMapping("/cities")
    @Operation(summary = "Cities that have at least one registered labour")
    public List<String> cities() {
        return service.cities();
    }

    @GetMapping("/work-types")
    @Operation(summary = "All supported work types")
    public List<WorkTypeInfo> workTypes() {
        return Arrays.stream(WorkType.values()).map(WorkTypeInfo::from).toList();
    }

    @GetMapping("/work-types/summary")
    @Operation(summary = "Labour count per work type near a location or in a city, e.g. Plumber 5, Carpenter 8")
    public List<WorkTypeSummary> workTypeSummary(
            @RequestParam(required = false) @DecimalMin("-90.0") @DecimalMax("90.0") Double lat,
            @RequestParam(required = false) @DecimalMin("-180.0") @DecimalMax("180.0") Double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) String city) {
        return service.workTypeSummary(lat, lng, radiusKm, city);
    }

    @GetMapping("/work-types/{workType}")
    @Operation(summary = "Labours of one work type, near a location or in a city")
    public List<LabourResponse> byWorkType(
            @PathVariable WorkType workType,
            @RequestParam(required = false) @DecimalMin("-90.0") @DecimalMax("90.0") Double lat,
            @RequestParam(required = false) @DecimalMin("-180.0") @DecimalMax("180.0") Double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) String city) {
        return service.byWorkType(workType, lat, lng, radiusKm, city);
    }

    // ----------------------------------------------------------------- writes

    @PostMapping
    @Operation(summary = "Register as a labour (also creates the user-service account)")
    public ResponseEntity<LabourResponse> register(@Valid @RequestBody LabourRequest request) {
        LabourResponse created = service.register(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id:\\d+}")
    @Operation(summary = "Update a labour profile")
    public LabourResponse update(@PathVariable Long id, @Valid @RequestBody LabourRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id:\\d+}/availability")
    @Operation(summary = "Mark a labour as available or busy")
    public LabourResponse setAvailability(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return service.setAvailability(id, request.available());
    }

    @DeleteMapping("/{id:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a labour profile")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @DeleteMapping("/by-user/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete the labour profile linked to a user (called by user-service)")
    public void deleteByUser(@PathVariable Long userId) {
        service.deleteByUserId(userId);
    }
}
