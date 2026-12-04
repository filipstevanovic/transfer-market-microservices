package com.fstevanovic.transfermarket.player;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole service on H2: HTTP, validation, JPA and error mapping, no mocks. */
@SpringBootTest
class PlayerApiTest {

    private static final String PLAYER = """
            {"teamId":10,"firstName":"Ada","lastName":"Lovelace","birthDate":"1995-05-05","careerStart":"2013-01-01"}""";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private long createPlayer() throws Exception {
        String body = mvc.perform(post("/player").contentType(MediaType.APPLICATION_JSON).content(PLAYER))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void createThenGet() throws Exception {
        long id = createPlayer();

        mvc.perform(get("/player/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ada"))
                .andExpect(jsonPath("$.teamId").value(10))
                .andExpect(jsonPath("$.birthDate").value("1995-05-05"));
    }

    @Test
    void listIncludesCreatedPlayers() throws Exception {
        createPlayer();

        mvc.perform(get("/player"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$[0].firstName").exists());
    }

    @Test
    void updateWithOnlyATeamIdMovesThePlayer() throws Exception {
        long id = createPlayer();

        mvc.perform(put("/player/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"teamId\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamId").value(20))
                .andExpect(jsonPath("$.lastName").value("Lovelace"));
    }

    @Test
    void deleteThenGetIsA404() throws Exception {
        long id = createPlayer();

        mvc.perform(delete("/player/" + id)).andExpect(status().isOk());
        mvc.perform(get("/player/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void invalidPlayerIsA400WithFieldDetails() throws Exception {
        mvc.perform(post("/player").contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details", hasItem(containsString("firstName:"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("lastName:"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("birthDate:"))));
    }

    @Test
    void missingPlayerIsA404OnUpdate() throws Exception {
        mvc.perform(put("/player/99999").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }
}
