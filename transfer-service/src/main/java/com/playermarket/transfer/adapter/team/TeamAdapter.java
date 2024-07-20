package com.playermarket.transfer.adapter.team;

import com.playermarket.transfer.domain.Team;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class TeamAdapter {

    private final RestTemplate restTemplate;

    @SuppressWarnings("unused")
    @Value("${team-service.url}")
    private String teamService;

    public ResponseEntity<Team> getTeam(Long teamId) {
        return restTemplate.getForEntity(teamService + "/team/" + teamId, Team.class);
    }
}
