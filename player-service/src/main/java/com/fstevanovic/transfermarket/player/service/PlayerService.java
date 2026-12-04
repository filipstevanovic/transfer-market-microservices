package com.fstevanovic.transfermarket.player.service;

import com.fstevanovic.transfermarket.player.domain.Player;
import com.fstevanovic.transfermarket.player.exception.ServiceException;
import com.fstevanovic.transfermarket.player.mapper.PlayerMapper;
import com.fstevanovic.transfermarket.player.model.PlayerOverview;
import com.fstevanovic.transfermarket.player.model.PlayerRequest;
import com.fstevanovic.transfermarket.player.model.PlayerResponse;
import com.fstevanovic.transfermarket.player.model.PlayerUpdateRequest;
import com.fstevanovic.transfermarket.player.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final PlayerMapper playerMapper;

    @Transactional(readOnly = true)
    public List<PlayerOverview> getPlayers() {
        return playerMapper.toOverviews(playerRepository.findAll());
    }

    @Transactional
    public PlayerResponse createPlayer(PlayerRequest request) {
        return playerMapper.toResponse(playerRepository.save(playerMapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public PlayerResponse getPlayerDetails(Long id) {
        return playerMapper.toResponse(find(id));
    }

    /** Only the fields present in the request are changed. */
    @Transactional
    public PlayerResponse updatePlayer(Long id, PlayerUpdateRequest request) {
        Player player = find(id);

        if (request.teamId() != null) {
            player.setTeamId(request.teamId());
        }
        if (request.firstName() != null) {
            player.setFirstName(request.firstName());
        }
        if (request.lastName() != null) {
            player.setLastName(request.lastName());
        }
        if (request.birthDate() != null) {
            player.setBirthDate(request.birthDate());
        }
        if (request.careerStart() != null) {
            player.setCareerStart(request.careerStart());
        }

        return playerMapper.toResponse(playerRepository.save(player));
    }

    @Transactional
    public PlayerResponse deletePlayer(Long id) {
        Player player = find(id);
        playerRepository.delete(player);
        return playerMapper.toResponse(player);
    }

    private Player find(Long id) {
        return playerRepository.findById(id)
                .orElseThrow(() -> ServiceException.notFound("The player with ID = " + id + " does not exist"));
    }
}
