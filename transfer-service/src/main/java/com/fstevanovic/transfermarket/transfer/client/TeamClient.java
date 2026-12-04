package com.fstevanovic.transfermarket.transfer.client;

import com.fstevanovic.transfermarket.transfer.exception.ServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Talks to the team service. A missing team is a 404 here; anything else is a bad gateway. */
@Component
public class TeamClient {

    private final RestClient client;

    public TeamClient(RestClient.Builder builder, @Value("${team-service.url}") String baseUrl) {
        this.client = builder.clone().baseUrl(baseUrl).build();
    }

    public TeamView getTeam(Long teamId) {
        try {
            return client.get().uri("/team/{id}", teamId).retrieve().body(TeamView.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw ServiceException.notFound("The team with ID = " + teamId + " does not exist");
        } catch (RestClientException e) {
            throw ServiceException.dependencyUnavailable("The team service is unavailable");
        }
    }
}
