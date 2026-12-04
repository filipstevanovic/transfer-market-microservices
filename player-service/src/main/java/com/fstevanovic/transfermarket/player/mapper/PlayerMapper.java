package com.fstevanovic.transfermarket.player.mapper;

import com.fstevanovic.transfermarket.player.domain.Player;
import com.fstevanovic.transfermarket.player.model.PlayerOverview;
import com.fstevanovic.transfermarket.player.model.PlayerRequest;
import com.fstevanovic.transfermarket.player.model.PlayerResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PlayerMapper {

    @Mapping(target = "id", ignore = true)
    Player toEntity(PlayerRequest request);

    PlayerResponse toResponse(Player player);

    List<PlayerOverview> toOverviews(List<Player> players);
}
