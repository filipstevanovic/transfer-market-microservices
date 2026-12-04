package com.fstevanovic.transfermarket.transfer;

import com.fstevanovic.transfermarket.transfer.domain.Transfer;
import com.fstevanovic.transfermarket.transfer.repository.TransferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The transfer service on a real PostgreSQL (Testcontainers) with the player and team services
 * replaced by a mock HTTP server. The point is the consistency story: a transfer whose last step
 * (moving the player) fails must not stay in the database. Needs a running Docker daemon.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Testcontainers
@Import(TransferApiPostgresTest.MockPeers.class)
class TransferApiPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String PLAYER = """
            {"id":1,"teamId":10,"firstName":"Ada","lastName":"Lovelace","birthDate":"1995-05-05","careerStart":"2013-01-01"}""";
    private static final String REDS = "{\"id\":10,\"name\":\"Reds\",\"teamCommissionPercentage\":10}";
    private static final String BLUES = "{\"id\":20,\"name\":\"Blues\",\"teamCommissionPercentage\":5}";
    private static final String REQUEST = """
            {"playerId":1,"teamIdFrom":10,"teamIdTo":20,"transferDate":"2025-01-01"}""";

    /** Binds the mock server to the builder the clients are created from. */
    @TestConfiguration
    static class MockPeers {

        static MockRestServiceServer server;

        @Bean
        @Primary
        RestClient.Builder mockedRestClientBuilder() {
            RestClient.Builder builder = RestClient.builder();
            server = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
            return builder;
        }
    }

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private TransferRepository transferRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        MockPeers.server.reset();
    }

    private static MockRestServiceServer peers() {
        return MockPeers.server;
    }

    private void expectValidationCalls() {
        peers().expect(requestTo("http://localhost:8082/player/1")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(PLAYER, MediaType.APPLICATION_JSON));
        peers().expect(requestTo("http://localhost:8081/team/10"))
                .andRespond(withSuccess(REDS, MediaType.APPLICATION_JSON));
        peers().expect(requestTo("http://localhost:8081/team/20"))
                .andRespond(withSuccess(BLUES, MediaType.APPLICATION_JSON));
    }

    @Test
    void createsTheTransferPricesItAndMovesThePlayer() throws Exception {
        expectValidationCalls();
        peers().expect(requestTo("http://localhost:8082/player/1")).andExpect(method(HttpMethod.PUT))
                .andExpect(content().json("{\"teamId\":20}", true)).andRespond(withNoContent());
        long before = transferRepository.count();

        mvc.perform(post("/transfer").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transferFee").value(546206.89))
                .andExpect(jsonPath("$.teamIdTo").value(20));

        peers().verify();
        assertThat(transferRepository.count()).isEqualTo(before + 1);
    }

    @Test
    void aFailedPlayerUpdateLeavesNoTransferBehind() throws Exception {
        expectValidationCalls();
        peers().expect(requestTo("http://localhost:8082/player/1")).andExpect(method(HttpMethod.PUT))
                .andRespond(withServerError());
        long before = transferRepository.count();

        mvc.perform(post("/transfer").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("The player service is unavailable"));

        assertThat(transferRepository.count()).isEqualTo(before);
    }

    @Test
    void playerFromAnotherTeamIsA409() throws Exception {
        peers().expect(requestTo("http://localhost:8082/player/1")).andRespond(withSuccess(
                PLAYER.replace("\"teamId\":10", "\"teamId\":77"), MediaType.APPLICATION_JSON));

        mvc.perform(post("/transfer").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownPlayerIsA404() throws Exception {
        peers().expect(requestTo("http://localhost:8082/player/1")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        mvc.perform(post("/transfer").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isNotFound());
    }

    @Test
    void incompleteRequestIsA400WithFieldDetails() throws Exception {
        mvc.perform(post("/transfer").contentType(MediaType.APPLICATION_JSON).content("{\"playerId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem(containsString("teamIdFrom:"))))
                .andExpect(jsonPath("$.details", hasItem(containsString("teamIdTo:"))));
    }

    @Test
    void getTransferAndPlayerHistory() throws Exception {
        long playerId = 4242L;
        for (long[] teamAndYear : new long[][] {{10, 2019}, {20, 2022}}) {
            Transfer transfer = new Transfer();
            transfer.setPlayerId(playerId);
            transfer.setTeamIdFrom(1L);
            transfer.setTeamIdTo(teamAndYear[0]);
            transfer.setTransferFee(BigDecimal.TEN);
            transfer.setTransferDate(LocalDate.of((int) teamAndYear[1], 1, 1));
            transferRepository.save(transfer);
        }
        peers().expect(requestTo("http://localhost:8081/team/10"))
                .andRespond(withSuccess(REDS, MediaType.APPLICATION_JSON));
        peers().expect(requestTo("http://localhost:8081/team/20"))
                .andRespond(withSuccess(BLUES, MediaType.APPLICATION_JSON));

        mvc.perform(get("/transfer/player/" + playerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].teamName").value("Blues"))
                .andExpect(jsonPath("$[1].teamName").value("Reds"));

        Long id = transferRepository.findAllByPlayerIdOrderByIdDesc(playerId).get(0).getId();
        mvc.perform(get("/transfer/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.teamIdTo").value(20));
        mvc.perform(get("/transfer/999999")).andExpect(status().isNotFound());
    }
}
