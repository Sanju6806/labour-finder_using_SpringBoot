package com.labourfinder.labour.service;

import com.labourfinder.labour.client.UserAccount;
import com.labourfinder.labour.client.UserServiceClient;
import com.labourfinder.labour.dto.LabourRequest;
import com.labourfinder.labour.dto.LabourResponse;
import com.labourfinder.labour.dto.PageResponse;
import com.labourfinder.labour.dto.WorkTypeSummary;
import com.labourfinder.labour.entity.Labour;
import com.labourfinder.labour.entity.WorkType;
import com.labourfinder.labour.exception.DuplicateResourceException;
import com.labourfinder.labour.exception.ResourceNotFoundException;
import com.labourfinder.labour.repository.LabourRepository;
import com.labourfinder.labour.util.GeoUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.labourfinder.labour.repository.LabourSpecifications.availableEquals;
import static com.labourfinder.labour.repository.LabourSpecifications.cityEquals;
import static com.labourfinder.labour.repository.LabourSpecifications.priceOverlaps;
import static com.labourfinder.labour.repository.LabourSpecifications.textMatches;
import static com.labourfinder.labour.repository.LabourSpecifications.workTypeEquals;

@Service
@Transactional(readOnly = true)
public class LabourService {

    public static final double DEFAULT_RADIUS_KM = 10.0;
    public static final double MAX_RADIUS_KM = 100.0;

    private final LabourRepository repository;
    private final UserServiceClient userClient;

    public LabourService(LabourRepository repository, UserServiceClient userClient) {
        this.repository = repository;
        this.userClient = userClient;
    }

    /** Search criteria for the list endpoint. Any field may be null. */
    public record SearchCriteria(String city, WorkType workType, Boolean available,
                                 BigDecimal minPrice, BigDecimal maxPrice, String q) {
    }

    // ---------------------------------------------------------------- queries

    public PageResponse<LabourResponse> search(SearchCriteria c, Pageable pageable) {
        Specification<Labour> spec = Specification.allOf(
                cityEquals(c.city()), workTypeEquals(c.workType()), availableEquals(c.available()),
                priceOverlaps(c.minPrice(), c.maxPrice()), textMatches(c.q()));
        return PageResponse.from(repository.findAll(spec, pageable).map(LabourResponse::from));
    }

    public LabourResponse getById(Long id) {
        return LabourResponse.from(find(id));
    }

    public LabourResponse getByUserId(Long userId) {
        return repository.findByUserId(userId).map(LabourResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("No labour profile for user " + userId));
    }

    /** Labours within radiusKm of (lat, lng), nearest first. */
    public List<LabourResponse> nearby(double lat, double lng, Double radiusKm, WorkType workType) {
        double radius = normalizeRadius(radiusKm);
        double[] box = GeoUtils.boundingBox(lat, lng, radius);
        List<Labour> candidates = workType == null
                ? repository.findInBoundingBox(box[0], box[1], box[2], box[3])
                : repository.findInBoundingBoxByWorkType(box[0], box[1], box[2], box[3], workType);
        return candidates.stream()
                .map(l -> Map.entry(l, GeoUtils.distanceKm(lat, lng, l.getLatitude(), l.getLongitude())))
                .filter(e -> e.getValue() <= radius)
                .sorted(Map.Entry.comparingByValue())
                .map(e -> LabourResponse.from(e.getKey(), e.getValue()))
                .toList();
    }

    /**
     * Count of labours per work type, every work type included (0 when none).
     * Scope: within radius of a location if given, else a city if given, else everywhere.
     */
    public List<WorkTypeSummary> workTypeSummary(Double lat, Double lng, Double radiusKm, String city) {
        Map<WorkType, Long> counts = new EnumMap<>(WorkType.class);
        if (lat != null && lng != null) {
            nearby(lat, lng, radiusKm, null).forEach(l -> counts.merge(l.workType(), 1L, Long::sum));
        } else {
            List<Object[]> rows = city == null || city.isBlank()
                    ? repository.countByWorkType()
                    : repository.countByWorkTypeInCity(city.trim());
            rows.forEach(r -> counts.put((WorkType) r[0], ((Number) r[1]).longValue()));
        }
        return Arrays.stream(WorkType.values())
                .map(t -> new WorkTypeSummary(t, t.getLabel(), counts.getOrDefault(t, 0L)))
                .sorted(Comparator.comparingLong(WorkTypeSummary::count).reversed()
                        .thenComparing(WorkTypeSummary::label))
                .toList();
    }

    /** Labours of one work type: nearest first when a location is given, else best rated in the city. */
    public List<LabourResponse> byWorkType(WorkType workType, Double lat, Double lng, Double radiusKm, String city) {
        if (lat != null && lng != null) {
            return nearby(lat, lng, radiusKm, workType);
        }
        Specification<Labour> spec = Specification.allOf(workTypeEquals(workType), cityEquals(city));
        return repository.findAll(spec, Sort.by(Sort.Direction.DESC, "rating"))
                .stream().map(LabourResponse::from).toList();
    }

    public List<String> cities() {
        return repository.findDistinctCities();
    }

    // -------------------------------------------------------------- commands

    /**
     * Registers a labour. The matching LABOUR account is found-or-created in user-service first,
     * so every registered labour is linked to a user id.
     */
    @Transactional
    public LabourResponse register(LabourRequest request) {
        String email = request.email().trim().toLowerCase();
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("A labour with email " + email + " is already registered");
        }
        UserAccount account = userClient.ensureLabourAccount(
                request.fullName().trim(), email, request.phone().trim(), request.city().trim());
        if (repository.existsByUserId(account.id())) {
            throw new DuplicateResourceException("User " + account.id() + " already has a labour profile");
        }
        Labour labour = new Labour();
        labour.setUserId(account.id());
        labour.setEmail(email);
        apply(labour, request);
        return LabourResponse.from(repository.save(labour));
    }

    @Transactional
    public LabourResponse update(Long id, LabourRequest request) {
        Labour labour = find(id);
        if (!labour.getEmail().equalsIgnoreCase(request.email().trim())) {
            throw new IllegalArgumentException("Email cannot be changed; it links the profile to the user account");
        }
        apply(labour, request);
        return LabourResponse.from(labour);
    }

    @Transactional
    public LabourResponse setAvailability(Long id, boolean available) {
        Labour labour = find(id);
        labour.setAvailable(available);
        return LabourResponse.from(labour);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    @Transactional
    public void deleteByUserId(Long userId) {
        Labour labour = repository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No labour profile for user " + userId));
        repository.delete(labour);
    }

    // --------------------------------------------------------------- helpers

    private Labour find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Labour " + id + " not found"));
    }

    private static void apply(Labour labour, LabourRequest r) {
        labour.setFullName(r.fullName().trim());
        labour.setPhone(r.phone().trim());
        labour.setWorkType(r.workType());
        labour.setExperienceYears(r.experienceYears());
        labour.setMinPrice(r.minPrice());
        labour.setMaxPrice(r.maxPrice());
        labour.setPriceUnit(r.priceUnit());
        labour.setCity(r.city().trim());
        labour.setArea(r.area() == null ? null : r.area().trim());
        labour.setLatitude(r.latitude());
        labour.setLongitude(r.longitude());
        labour.setSkills(r.skills() == null ? null
                : r.skills().stream().map(String::trim).filter(s -> !s.isEmpty()).distinct()
                .collect(Collectors.joining(",")));
        labour.setBio(r.bio() == null ? null : r.bio().trim());
    }

    private static double normalizeRadius(Double radiusKm) {
        if (radiusKm == null) {
            return DEFAULT_RADIUS_KM;
        }
        if (radiusKm <= 0) {
            throw new IllegalArgumentException("radiusKm must be greater than 0");
        }
        return Math.min(radiusKm, MAX_RADIUS_KM);
    }
}
