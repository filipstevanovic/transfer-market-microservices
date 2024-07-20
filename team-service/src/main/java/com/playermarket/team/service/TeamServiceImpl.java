package com.playermarket.team.service;

import com.playermarket.team.domain.Team;
import com.playermarket.team.exception.ServiceException;
import com.playermarket.team.mapper.TeamMapper;
import com.playermarket.team.model.TeamRequest;
import com.playermarket.team.model.TeamResponse;
import com.playermarket.team.repository.TeamRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@AllArgsConstructor
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;

    @Override
    public TeamResponse createTeam(TeamRequest teamRequest) {
        Team team = teamRepository.save(TeamMapper.MAPPER.teamRequestToTeam(teamRequest));

        return TeamMapper.MAPPER.teamToTeamResponse(team);
    }

    @Override
    public TeamResponse getTeamDetails(Long id) {
        Team team = teamRepository.findById(id).orElseThrow(() -> getServiceException(id));

        return TeamMapper.MAPPER.teamToTeamResponse(team);
    }

    @Override
    public TeamResponse updateTeam(Long id, TeamRequest teamRequest) {
        Team team = teamRepository.findById(id).orElseThrow(() -> getServiceException(id));

        if (teamRequest.getName() != null) {
            team.setName(teamRequest.getName());
        }
        if (teamRequest.getTeamCommissionPercentage() != null) {
            team.setTeamCommissionPercentage(teamRequest.getTeamCommissionPercentage());
        }

        return TeamMapper.MAPPER.teamToTeamResponse(teamRepository.save(team));
    }

    @Override
    public TeamResponse deleteTeam(Long id) {
        Team team = teamRepository.findById(id).orElseThrow(() -> getServiceException(id));

        teamRepository.delete(team);

        return TeamMapper.MAPPER.teamToTeamResponse(team);
    }

    private ServiceException getServiceException(Long id) {
        String message = "The team with ID = " + id + " does not exist";
        log.error(message);
        return new ServiceException(message);
    }
}
