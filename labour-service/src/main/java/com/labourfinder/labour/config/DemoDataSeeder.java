package com.labourfinder.labour.config;

import com.labourfinder.labour.entity.Labour;
import com.labourfinder.labour.entity.PriceUnit;
import com.labourfinder.labour.entity.WorkType;
import com.labourfinder.labour.repository.LabourRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Seeds demo labours around a few cities so the home page has data on first run.
 * Runs only when the table is empty and app.seed.enabled=true. Demo rows have no user-service account (userId null).
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final int PER_CITY = 40;

    private record City(String name, double lat, double lng, List<String> areas) {
    }

    private static final List<City> CITIES = List.of(
            new City("Bengaluru", 12.9716, 77.5946,
                    List.of("Koramangala", "Indiranagar", "Whitefield", "Jayanagar", "HSR Layout", "Malleshwaram")),
            new City("Hyderabad", 17.3850, 78.4867,
                    List.of("Madhapur", "Gachibowli", "Kukatpally", "Banjara Hills", "Secunderabad", "Kondapur")),
            new City("Mumbai", 19.0760, 72.8777,
                    List.of("Andheri", "Bandra", "Powai", "Dadar", "Borivali", "Chembur")),
            new City("Delhi", 28.6139, 77.2090,
                    List.of("Dwarka", "Rohini", "Saket", "Karol Bagh", "Lajpat Nagar", "Janakpuri")),
            new City("Pune", 18.5204, 73.8567,
                    List.of("Kothrud", "Hinjewadi", "Baner", "Viman Nagar", "Hadapsar", "Wakad")),
            new City("Chennai", 13.0827, 80.2707,
                    List.of("T Nagar", "Adyar", "Velachery", "Anna Nagar", "Tambaram", "Porur")));

    private static final List<String> FIRST = List.of("Ravi", "Suresh", "Manjunath", "Imran", "Prakash", "Anil",
            "Ramesh", "Vijay", "Arjun", "Salim", "Gopal", "Kiran", "Mahesh", "Deepak", "Rahul", "Sunil", "Farhan",
            "Naveen", "Lakshmi", "Priya", "Kavya", "Sunita", "Anjali", "Rekha");
    private static final List<String> LAST = List.of("Kumar", "Reddy", "Sharma", "Patil", "Khan", "Gowda", "Naidu",
            "Singh", "Yadav", "Iyer", "Shetty", "Das", "Pillai", "Joshi");

    /** Typical skills and INR price band per work type: {skills, min, max, unit}. */
    private static final Map<WorkType, Object[]> PROFILES = Map.ofEntries(
            Map.entry(WorkType.CARPENTER, new Object[]{List.of("Furniture repair", "Modular kitchen", "Door fitting", "Wardrobes"), 400, 1200, PriceUnit.PER_HOUR}),
            Map.entry(WorkType.PLUMBER, new Object[]{List.of("Leak repair", "Bathroom fitting", "Pipe installation", "Water heater"), 300, 900, PriceUnit.PER_HOUR}),
            Map.entry(WorkType.ELECTRICIAN, new Object[]{List.of("Wiring", "Fan installation", "Switchboard repair", "Inverter setup"), 300, 1000, PriceUnit.PER_HOUR}),
            Map.entry(WorkType.PAINTER, new Object[]{List.of("Interior painting", "Exterior painting", "Texture walls", "Waterproofing"), 800, 2500, PriceUnit.PER_DAY}),
            Map.entry(WorkType.MASON, new Object[]{List.of("Brick work", "Tiling", "Plastering", "Flooring"), 900, 2000, PriceUnit.PER_DAY}),
            Map.entry(WorkType.WELDER, new Object[]{List.of("Gate fabrication", "Grill work", "Arc welding", "Railings"), 500, 1500, PriceUnit.PER_HOUR}),
            Map.entry(WorkType.MECHANIC, new Object[]{List.of("Two-wheeler service", "Car repair", "Battery", "Engine tuning"), 400, 1500, PriceUnit.PER_JOB}),
            Map.entry(WorkType.AC_TECHNICIAN, new Object[]{List.of("AC service", "Gas refill", "Installation", "Split AC"), 500, 2500, PriceUnit.PER_JOB}),
            Map.entry(WorkType.CLEANER, new Object[]{List.of("Deep cleaning", "Kitchen cleaning", "Sofa cleaning", "Bathroom"), 200, 600, PriceUnit.PER_HOUR}),
            Map.entry(WorkType.GARDENER, new Object[]{List.of("Lawn care", "Pruning", "Terrace garden", "Planting"), 500, 1200, PriceUnit.PER_DAY}),
            Map.entry(WorkType.PACKER_MOVER, new Object[]{List.of("Home shifting", "Packing", "Loading", "Furniture moving"), 3000, 15000, PriceUnit.PER_JOB}),
            Map.entry(WorkType.DRIVER, new Object[]{List.of("Car driving", "Outstation trips", "Night driving", "Commercial licence"), 800, 1500, PriceUnit.PER_DAY}));

    private final LabourRepository repository;

    public DemoDataSeeder(LabourRepository repository) {
        this.repository = repository;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        Random rnd = new Random(42);
        WorkType[] types = WorkType.values();
        List<Labour> labours = new ArrayList<>();
        int seq = 1;
        for (City city : CITIES) {
            for (int i = 0; i < PER_CITY; i++, seq++) {
                WorkType type = types[rnd.nextInt(types.length)];
                Object[] p = PROFILES.get(type);
                List<String> skills = new ArrayList<>((List<String>) p[0]);
                Collections.shuffle(skills, rnd);
                int baseMin = (Integer) p[1];
                int baseMax = (Integer) p[2];
                int min = roundTo50(baseMin + rnd.nextInt(Math.max(1, (baseMax - baseMin) / 2)));
                int max = roundTo50(min + (baseMax - baseMin) / 3 + rnd.nextInt(Math.max(1, (baseMax - baseMin) / 2)));
                int experience = 1 + rnd.nextInt(20);
                String first = FIRST.get(rnd.nextInt(FIRST.size()));
                String last = LAST.get(rnd.nextInt(LAST.size()));
                String area = city.areas().get(rnd.nextInt(city.areas().size()));

                Labour l = new Labour();
                l.setFullName(first + " " + last);
                l.setEmail("demo" + seq + "@labourfinder.demo");
                l.setPhone("+91 9" + String.format("%09d", rnd.nextInt(1_000_000_000)));
                l.setWorkType(type);
                l.setExperienceYears(experience);
                l.setMinPrice(BigDecimal.valueOf(min));
                l.setMaxPrice(BigDecimal.valueOf(Math.max(max, min)));
                l.setPriceUnit((PriceUnit) p[3]);
                l.setCity(city.name());
                l.setArea(area);
                // Scatter within roughly 12 km of the city centre.
                l.setLatitude(city.lat() + (rnd.nextDouble() - 0.5) * 0.22);
                l.setLongitude(city.lng() + (rnd.nextDouble() - 0.5) * 0.22);
                l.setSkills(String.join(",", skills.subList(0, 2 + rnd.nextInt(skills.size() - 1))));
                l.setBio(experience + " years of experience as a " + type.getLabel().toLowerCase()
                        + " in " + area + ". Punctual, clean work and fair pricing.");
                l.setRating(Math.round((3.5 + rnd.nextDouble() * 1.5) * 10) / 10.0);
                l.setJobsCompleted(experience * (5 + rnd.nextInt(25)));
                l.setAvailable(rnd.nextInt(5) != 0);
                labours.add(l);
            }
        }
        repository.saveAll(labours);
        log.info("Seeded {} demo labours across {} cities", labours.size(), CITIES.size());
    }

    private static int roundTo50(int value) {
        return Math.max(50, Math.round(value / 50f) * 50);
    }
}
