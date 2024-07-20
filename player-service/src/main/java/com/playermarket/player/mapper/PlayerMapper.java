package com.playermarket.player.mapper;

import com.playermarket.player.domain.Player;
import com.playermarket.player.model.PlayerOverview;
import com.playermarket.player.model.PlayerRequest;
import com.playermarket.player.model.PlayerResponse;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface PlayerMapper {

    PlayerMapper MAPPER = Mappers.getMapper(PlayerMapper.class);

    Player playerRequestToPlayer(PlayerRequest playerRequest);

    PlayerResponse playerToPlayerResponse(Player player);

    List<PlayerOverview> playerListToRestModel(List<Player> playerList);
}
