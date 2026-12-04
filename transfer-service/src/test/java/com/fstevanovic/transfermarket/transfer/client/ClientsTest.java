package com.fstevanovic.transfermarket.transfer.client;

import com.fstevanovic.transfermarket.transfer.exception.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** How the HTTP clients translate what the other services answer. */
class ClientsTest {

    private MockRestServiceServer server;
    private PlayerClient playerClient;
    private TeamClient teamClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).ignoreExpectOrder(true).build();
        playerClient = new PlayerClient(builder, "http://player");
        teamClient = new TeamClient(builder, "http://team");
    }

    @Test
    void getPlayerParsesTheResponseAndIgnoresUnknownFields() {
        server.expect(requestTo("http://player/player/1")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":1,"teamId":10,"firstName":"Ada","lastName":"L","birthDate":"1995-05-05",
                         "careerStart":"2013-01-01","somethingNew":true}""", MediaType.APPLICATION_JSON));

        PlayerView player = playerClient.getPlayer(1L);

        assertThat(player.teamId()).isEqualTo(10L);
        assertThat(player.birthDate()).isEqualTo(LocalDate.of(1995, 5, 5));
        server.verify();
    }

    @Test
    void missingPlayerIsNotFound() {
        server.expect(requestTo("http://player/player/1")).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> playerClient.getPlayer(1L)).isInstanceOfSatisfying(ServiceException.class, e -> {
            assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(e.getMessage()).isEqualTo("The player with ID = 1 does not exist");
        });
    }

    @Test
    void playerServiceErrorIsABadGateway() {
        server.expect(requestTo("http://player/player/1")).andRespond(withServerError());

        assertThatThrownBy(() -> playerClient.getPlayer(1L)).isInstanceOfSatisfying(ServiceException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void unreachablePlayerServiceIsABadGateway() {
        server.expect(requestTo("http://player/player/1"))
                .andRespond(withException(new SocketTimeoutException("timed out")));

        assertThatThrownBy(() -> playerClient.getPlayer(1L)).isInstanceOfSatisfying(ServiceException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void moveToTeamSendsOnlyTheTeamId() {
        server.expect(requestTo("http://player/player/1")).andExpect(method(HttpMethod.PUT))
                .andExpect(content().json("{\"teamId\":20}", true)).andRespond(withNoContent());

        playerClient.moveToTeam(1L, 20L);

        server.verify();
    }

    @Test
    void moveToTeamMapsMissingPlayerAndFailures() {
        server.expect(requestTo("http://player/player/1")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("http://player/player/2")).andRespond(withServerError());

        assertThatThrownBy(() -> playerClient.moveToTeam(1L, 20L)).isInstanceOfSatisfying(ServiceException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> playerClient.moveToTeam(2L, 20L)).isInstanceOfSatisfying(ServiceException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void getTeamParsesTheResponse() {
        server.expect(requestTo("http://team/team/10")).andRespond(withSuccess(
                "{\"id\":10,\"name\":\"Reds\",\"teamCommissionPercentage\":12.5}", MediaType.APPLICATION_JSON));

        TeamView team = teamClient.getTeam(10L);

        assertThat(team.name()).isEqualTo("Reds");
        assertThat(team.teamCommissionPercentage()).isEqualByComparingTo("12.5");
    }

    @Test
    void getTeamMapsMissingTeamAndFailures() {
        server.expect(requestTo("http://team/team/1")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("http://team/team/2")).andRespond(withServerError());

        assertThatThrownBy(() -> teamClient.getTeam(1L)).isInstanceOfSatisfying(ServiceException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> teamClient.getTeam(2L)).isInstanceOfSatisfying(ServiceException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
