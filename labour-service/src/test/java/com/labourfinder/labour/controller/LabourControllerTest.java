package com.labourfinder.labour.controller;

import com.labourfinder.labour.client.UserAccount;
import com.labourfinder.labour.client.UserServiceClient;
import com.labourfinder.labour.exception.ServiceUnavailableException;
import com.labourfinder.labour.repository.LabourRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LabourControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private LabourRepository repository;

    @MockBean
    private UserServiceClient userClient;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private static String body(String email, String workType, double lat, double lng) {
        return body(email, workType, lat, lng, "Bengaluru");
    }

    private static String body(String email, String workType, double lat, double lng, String city) {
        return """
                {"fullName":"Ravi Kumar","phone":"+91 9876543210","email":"%s","workType":"%s",
                 "experienceYears":6,"minPrice":300,"maxPrice":800,"priceUnit":"PER_HOUR",
                 "city":"%s","area":"Koramangala","latitude":%s,"longitude":%s,
                 "skills":["Leak repair","Pipe fitting"],"bio":"Reliable"}
                """.formatted(email, workType, city, lat, lng);
    }

    private void register(String email, String workType, double lat, double lng, long userId) throws Exception {
        register(email, workType, lat, lng, userId, "Bengaluru");
    }

    private void register(String email, String workType, double lat, double lng, long userId, String city)
            throws Exception {
        when(userClient.ensureLabourAccount(anyString(), eq(email), anyString(), anyString()))
                .thenReturn(new UserAccount(userId, "Ravi Kumar", email, "+91 9876543210", "Bengaluru", "LABOUR"));
        mvc.perform(post("/api/labours").contentType(MediaType.APPLICATION_JSON)
                        .content(body(email, workType, lat, lng, city)))
                .andExpect(status().isCreated());
    }

    @Test
    void registerLinksUserAccountAndReturnsLocation() throws Exception {
        when(userClient.ensureLabourAccount(anyString(), eq("ravi@example.com"), anyString(), anyString()))
                .thenReturn(new UserAccount(42L, "Ravi Kumar", "ravi@example.com", "+91 9876543210", "Bengaluru", "LABOUR"));

        mvc.perform(post("/api/labours").contentType(MediaType.APPLICATION_JSON)
                        .content(body("ravi@example.com", "PLUMBER", 12.9352, 77.6245)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.userId").value(42))
                .andExpect(jsonPath("$.workTypeLabel").value("Plumber"))
                .andExpect(jsonPath("$.skills", hasSize(2)));

        mvc.perform(get("/api/labours/by-user/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ravi@example.com"));
    }

    @Test
    void duplicateEmailIsRejectedWith409() throws Exception {
        register("dup@example.com", "PLUMBER", 12.93, 77.62, 1L);
        mvc.perform(post("/api/labours").contentType(MediaType.APPLICATION_JSON)
                        .content(body("dup@example.com", "PLUMBER", 12.93, 77.62)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidPriceRangeIsRejectedWith400() throws Exception {
        String bad = body("x@example.com", "PLUMBER", 12.93, 77.62).replace("\"maxPrice\":800", "\"maxPrice\":100");
        mvc.perform(post("/api/labours").contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.priceRangeValid").exists());
    }

    @Test
    void userServiceDownReturns503() throws Exception {
        when(userClient.ensureLabourAccount(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new ServiceUnavailableException("User service is currently unavailable"));
        mvc.perform(post("/api/labours").contentType(MediaType.APPLICATION_JSON)
                        .content(body("down@example.com", "PLUMBER", 12.93, 77.62)))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void nearbyAndSummaryOnlyCountLaboursInsideRadius() throws Exception {
        register("a@example.com", "PLUMBER", 12.9600, 77.6000, 1L);    // ~1.4 km from centre
        register("b@example.com", "CARPENTER", 12.9784, 77.6408, 2L);  // Indiranagar, ~5.1 km
        register("c@example.com", "PLUMBER", 13.0827, 80.2707, 3L, "Chennai");    // Chennai, ~290 km

        mvc.perform(get("/api/labours/nearby").param("lat", "12.9716").param("lng", "77.5946").param("radiusKm", "15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].email").value("a@example.com"))
                .andExpect(jsonPath("$[0].distanceKm").isNumber());

        mvc.perform(get("/api/labours/work-types/summary").param("lat", "12.9716").param("lng", "77.5946")
                        .param("radiusKm", "15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.workType=='PLUMBER')].count").value(1))
                .andExpect(jsonPath("$[?(@.workType=='CARPENTER')].count").value(1));

        mvc.perform(get("/api/labours/work-types/PLUMBER").param("city", "Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void availabilityPatchAndDelete() throws Exception {
        register("p@example.com", "PAINTER", 12.93, 77.62, 7L);
        long id = repository.findByUserId(7L).orElseThrow().getId();

        mvc.perform(patch("/api/labours/{id}/availability", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mvc.perform(get("/api/labours").param("available", "false"))
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(delete("/api/labours/by-user/7")).andExpect(status().isNoContent());
        mvc.perform(get("/api/labours/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void unknownWorkTypeIsBadRequest() throws Exception {
        mvc.perform(get("/api/labours/work-types/ASTRONAUT")).andExpect(status().isBadRequest());
    }
}
