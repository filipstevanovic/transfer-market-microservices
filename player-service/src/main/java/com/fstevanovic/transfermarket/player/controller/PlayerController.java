package com.fstevanovic.transfermarket.player.controller;

import com.fstevanovic.transfermarket.player.model.PlayerOverview;
import com.fstevanovic.transfermarket.player.model.PlayerRequest;
import com.fstevanovic.transfermarket.player.model.PlayerResponse;
import com.fstevanovic.transfermarket.player.model.PlayerUpdateRequest;
import com.fstevanovic.transfermarket.player.service.PlayerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Implements the interface generated from {@code rest-api.yaml}; errors are handled centrally. */
@RestController
@RequiredArgsConstructor
public class PlayerController implements PlayerApi {

    private final PlayerService playerService;

    @Override
    public ResponseEntity<List<PlayerOverview>> getPlayers() {
        return ResponseEntity.ok(playerService.getPlayers());
    }

    @Override
    public ResponseEntity<PlayerResponse> createPlayer(PlayerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(playerService.createPlayer(request));
    }

    @Override
    public ResponseEntity<PlayerResponse> getPlayerDetails(Long id) {
        return ResponseEntity.ok(playerService.getPlayerDetails(id));
    }

    @Override
    public ResponseEntity<PlayerResponse> updatePlayer(Long id, PlayerUpdateRequest request) {
        return ResponseEntity.ok(playerService.updatePlayer(id, request));
    }

    @Override
    public ResponseEntity<PlayerResponse> deletePlayer(Long id) {
        return ResponseEntity.ok(playerService.deletePlayer(id));
    }
}
