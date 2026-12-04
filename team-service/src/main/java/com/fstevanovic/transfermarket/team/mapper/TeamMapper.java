package com.fstevanovic.transfermarket.team.mapper;

import com.fstevanovic.transfermarket.team.domain.Team;
import com.fstevanovic.transfermarket.team.model.TeamRequest;
import com.fstevanovic.transfermarket.team.model.TeamResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TeamMapper {

    @Mapping(target = "id", ignore = true)
    Team toEntity(TeamRequest request);

    TeamResponse toResponse(Team team);
}
