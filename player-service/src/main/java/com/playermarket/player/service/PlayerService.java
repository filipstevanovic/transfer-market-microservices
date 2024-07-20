package com.playermarket.player.service;

import com.playermarket.player.model.PlayerOverview;
import com.playermarket.player.model.PlayerRequest;
import com.playermarket.player.model.PlayerResponse;

import java.util.List;

public interface PlayerService {

    List<PlayerOverview> getPlayers();

    PlayerResponse createPlayer(PlayerRequest playerRequest);

    PlayerResponse getPlayerDetails(Long id);

    PlayerResponse updatePlayer(Long id, PlayerRequest teamRequest);

    PlayerResponse deletePlayer(Long id);
}
