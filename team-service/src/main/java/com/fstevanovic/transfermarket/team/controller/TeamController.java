package com.fstevanovic.transfermarket.team.controller;

import com.fstevanovic.transfermarket.team.model.TeamRequest;
import com.fstevanovic.transfermarket.team.model.TeamResponse;
import com.fstevanovic.transfermarket.team.model.TeamUpdateRequest;
import com.fstevanovic.transfermarket.team.service.TeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/** Implements the interface generated from {@code rest-api.yaml}; errors are handled centrally. */
@RestController
@RequiredArgsConstructor
public class TeamController implements TeamApi {

    private final TeamService teamService;

    @Override
    public ResponseEntity<TeamResponse> createTeam(TeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.createTeam(request));
    }

    @Override
    public ResponseEntity<TeamResponse> getTeamDetails(Long id) {
        return ResponseEntity.ok(teamService.getTeamDetails(id));
    }

    @Override
    public ResponseEntity<TeamResponse> updateTeam(Long id, TeamUpdateRequest request) {
        return ResponseEntity.ok(teamService.updateTeam(id, request));
    }

    @Override
    public ResponseEntity<TeamResponse> deleteTeam(Long id) {
        return ResponseEntity.ok(teamService.deleteTeam(id));
    }
}
