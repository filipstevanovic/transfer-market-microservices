package com.fstevanovic.transfermarket.team.service;

import com.fstevanovic.transfermarket.team.domain.Team;
import com.fstevanovic.transfermarket.team.exception.ServiceException;
import com.fstevanovic.transfermarket.team.mapper.TeamMapper;
import com.fstevanovic.transfermarket.team.model.TeamRequest;
import com.fstevanovic.transfermarket.team.model.TeamResponse;
import com.fstevanovic.transfermarket.team.model.TeamUpdateRequest;
import com.fstevanovic.transfermarket.team.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMapper teamMapper;

    @Transactional
    public TeamResponse createTeam(TeamRequest request) {
        return teamMapper.toResponse(teamRepository.save(teamMapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public TeamResponse getTeamDetails(Long id) {
        return teamMapper.toResponse(find(id));
    }

    /** Only the fields present in the request are changed. */
    @Transactional
    public TeamResponse updateTeam(Long id, TeamUpdateRequest request) {
        Team team = find(id);

        if (request.name() != null) {
            team.setName(request.name());
        }
        if (request.teamCommissionPercentage() != null) {
            team.setTeamCommissionPercentage(request.teamCommissionPercentage());
        }

        return teamMapper.toResponse(teamRepository.save(team));
    }

    @Transactional
    public TeamResponse deleteTeam(Long id) {
        Team team = find(id);
        teamRepository.delete(team);
        return teamMapper.toResponse(team);
    }

    private Team find(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> ServiceException.notFound("The team with ID = " + id + " does not exist"));
    }
}
