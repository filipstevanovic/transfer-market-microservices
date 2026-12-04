package com.fstevanovic.transfermarket.transfer.client;

import com.fstevanovic.transfermarket.transfer.exception.ServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/** Talks to the player service. A missing player is a 404 here; anything else is a bad gateway. */
@Component
public class PlayerClient {

    private final RestClient client;

    public PlayerClient(RestClient.Builder builder, @Value("${player-service.url}") String baseUrl) {
        this.client = builder.clone().baseUrl(baseUrl).build();
    }

    public PlayerView getPlayer(Long playerId) {
        try {
            return client.get().uri("/player/{id}", playerId).retrieve().body(PlayerView.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw ServiceException.notFound("The player with ID = " + playerId + " does not exist");
        } catch (RestClientException e) {
            throw ServiceException.dependencyUnavailable("The player service is unavailable");
        }
    }

    public void moveToTeam(Long playerId, Long teamId) {
        try {
            client.put().uri("/player/{id}", playerId).body(Map.of("teamId", teamId)).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw ServiceException.notFound("The player with ID = " + playerId + " does not exist");
        } catch (RestClientException e) {
            throw ServiceException.dependencyUnavailable("The player service is unavailable");
        }
    }
}
