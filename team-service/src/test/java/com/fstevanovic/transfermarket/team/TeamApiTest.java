package com.fstevanovic.transfermarket.team;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole service on H2: HTTP, validation, JPA and error mapping, no mocks. */
@SpringBootTest
class TeamApiTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private long createTeam(String name, String commission) throws Exception {
        String body = mvc.perform(post("/team").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"teamCommissionPercentage\":%s}".formatted(name, commission)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void createThenGet() throws Exception {
        long id = createTeam("Reds", "10");

        mvc.perform(get("/team/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Reds"))
                .andExpect(jsonPath("$.teamCommissionPercentage").value(10));
    }

    @Test
    void partialUpdateKeepsTheOtherFields() throws Exception {
        long id = createTeam("Reds", "10");

        mvc.perform(put("/team/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Blues\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Blues"))
                .andExpect(jsonPath("$.teamCommissionPercentage").value(10));
    }

    @Test
    void deleteThenGetIsA404() throws Exception {
        long id = createTeam("Reds", "10");

        mvc.perform(delete("/team/" + id)).andExpect(status().isOk());
        mvc.perform(get("/team/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("The team with ID = " + id + " does not exist"));
    }

    @Test
    void invalidTeamIsA400WithFieldDetails() throws Exception {
        mvc.perform(post("/team").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"teamCommissionPercentage\":150}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details", hasItem(containsString("name:"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("teamCommissionPercentage:"))));
    }

    @Test
    void invalidUpdateIsA400() throws Exception {
        long id = createTeam("Reds", "10");

        mvc.perform(put("/team/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamCommissionPercentage\":-1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingTeamIsA404OnUpdateAndDelete() throws Exception {
        mvc.perform(put("/team/99999").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/team/99999")).andExpect(status().isNotFound());
    }

    @Test
    void malformedJsonIsA400() throws Exception {
        mvc.perform(post("/team").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonNumericIdIsA400() throws Exception {
        mvc.perform(get("/team/not-a-number")).andExpect(status().isBadRequest());
    }
}
