package com.playermarket.team.service;

import com.playermarket.team.model.TeamRequest;
import com.playermarket.team.model.TeamResponse;

public interface TeamService {

    TeamResponse createTeam(TeamRequest teamRequest);

    TeamResponse getTeamDetails(Long id);

    TeamResponse updateTeam(Long id, TeamRequest teamRequest);

    TeamResponse deleteTeam(Long id);
}
