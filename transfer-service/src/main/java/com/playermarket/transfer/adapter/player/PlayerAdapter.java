package com.playermarket.transfer.adapter.player;

import com.playermarket.transfer.domain.Player;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class PlayerAdapter {

    private final RestTemplate restTemplate;

    @SuppressWarnings("unused")
    @Value("${player-service.url}")
    private String playerService;

    public void updatePlayer(Long playerId, Long teamId) {
        Player player = new Player();
        player.setTeamId(teamId);
        HttpEntity<Player> request = new HttpEntity<>(player);

        restTemplate.put(playerService + "/player/" + playerId, request, Player.class);
    }

    public ResponseEntity<Player> getPlayer(Long playerId) {
        return restTemplate.getForEntity(playerService + "/player/" + playerId, Player.class);
    }
}
