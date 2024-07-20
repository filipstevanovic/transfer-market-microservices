package com.playermarket.team.mapper;

import com.playermarket.team.domain.Team;
import com.playermarket.team.model.TeamRequest;
import com.playermarket.team.model.TeamResponse;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface TeamMapper {

    TeamMapper MAPPER = Mappers.getMapper(TeamMapper.class);

    Team teamRequestToTeam(TeamRequest teamRequest);

    TeamResponse teamToTeamResponse(Team team);
}
