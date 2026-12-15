package com.labourfinder.user.controller;

import com.labourfinder.user.client.LabourProfile;
import com.labourfinder.user.client.LabourServiceClient;
import com.labourfinder.user.exception.ServiceUnavailableException;
import com.labourfinder.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository repository;

    @MockBean
    private LabourServiceClient labourClient;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private static final String ASHA = """
            {"fullName":"Asha Rao","email":"Asha@Example.com","phone":"+91 9000000001","city":"Pune"}
            """;

    private long createAsha() throws Exception {
        String json = mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(ASHA))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(json.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void createDefaultsToCustomerAndNormalisesEmail() throws Exception {
        long id = createAsha();
        mvc.perform(get("/api/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.email").value("asha@example.com"));
        mvc.perform(get("/api/users/search").param("email", "ASHA@example.com"))
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void duplicateEmailIs409() throws Exception {
        createAsha();
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(ASHA))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidPayloadIs400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"nope\",\"phone\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists());
    }

    @Test
    void labourAccountIsCreatedOnceThenReusedAndPromoted() throws Exception {
        long id = createAsha();
        mvc.perform(post("/api/users/labour-accounts").contentType(MediaType.APPLICATION_JSON).content(ASHA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.role").value("LABOUR"));

        mvc.perform(post("/api/users/labour-accounts").contentType(MediaType.APPLICATION_JSON)
                        .content(ASHA.replace("Asha@Example.com", "new@example.com")))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/users").param("role", "LABOUR")).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void profileIncludesLabourDetailsAndDegradesWhenLabourServiceDown() throws Exception {
        mvc.perform(post("/api/users/labour-accounts").contentType(MediaType.APPLICATION_JSON).content(ASHA));
        long id = repository.findByEmailIgnoreCase("asha@example.com").orElseThrow().getId();

        when(labourClient.findByUserId(id)).thenReturn(Optional.of(new LabourProfile(9L, "PLUMBER", "Plumber", 5,
                BigDecimal.valueOf(300), BigDecimal.valueOf(800), "PER_HOUR", "Pune", true, 4.5)));
        mvc.perform(get("/api/users/{id}/profile", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.labourProfile.workType").value("PLUMBER"))
                .andExpect(jsonPath("$.labourServiceAvailable").value(true));

        when(labourClient.findByUserId(id)).thenThrow(new ServiceUnavailableException("down"));
        mvc.perform(get("/api/users/{id}/profile", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.labourServiceAvailable").value(false))
                .andExpect(jsonPath("$.user.id").value(id));
    }

    @Test
    void deletingLabourUserRemovesLabourProfileFirst() throws Exception {
        mvc.perform(post("/api/users/labour-accounts").contentType(MediaType.APPLICATION_JSON).content(ASHA));
        long id = repository.findByEmailIgnoreCase("asha@example.com").orElseThrow().getId();

        mvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNoContent());
        verify(labourClient).deleteByUserId(id);
        mvc.perform(get("/api/users/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void deleteIsRefusedWhenLabourServiceDown() throws Exception {
        mvc.perform(post("/api/users/labour-accounts").contentType(MediaType.APPLICATION_JSON).content(ASHA));
        long id = repository.findByEmailIgnoreCase("asha@example.com").orElseThrow().getId();
        doThrow(new ServiceUnavailableException("down")).when(labourClient).deleteByUserId(anyLong());

        mvc.perform(delete("/api/users/{id}", id)).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/users/{id}", id)).andExpect(status().isOk());
    }

    @Test
    void updateChangesFields() throws Exception {
        long id = createAsha();
        mvc.perform(put("/api/users/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(ASHA.replace("Pune", "Mumbai")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Mumbai"));
    }
}
