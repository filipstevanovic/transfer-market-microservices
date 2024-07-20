package com.playermarket.player.service;

import com.playermarket.player.domain.Player;
import com.playermarket.player.exception.ServiceException;
import com.playermarket.player.mapper.PlayerMapper;
import com.playermarket.player.model.PlayerOverview;
import com.playermarket.player.model.PlayerRequest;
import com.playermarket.player.model.PlayerResponse;
import com.playermarket.player.repository.PlayerRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@AllArgsConstructor
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepository playerRepository;

    @Override
    public List<PlayerOverview> getPlayers() {
        List<Player> playerList = playerRepository.findAll();

        return PlayerMapper.MAPPER.playerListToRestModel(playerList);
    }

    @Override
    public PlayerResponse createPlayer(PlayerRequest playerRequest) {
        Player player = playerRepository.save(PlayerMapper.MAPPER.playerRequestToPlayer(playerRequest));

        return PlayerMapper.MAPPER.playerToPlayerResponse(player);
    }

    @Override
    public PlayerResponse getPlayerDetails(Long id) {
        Player player = playerRepository.findById(id).orElseThrow(() -> getServiceException(id));

        return PlayerMapper.MAPPER.playerToPlayerResponse(player);
    }

    @Override
    public PlayerResponse updatePlayer(Long id, PlayerRequest playerRequest) {
        Player player = playerRepository.findById(id).orElseThrow(() -> getServiceException(id));

        if (playerRequest.getTeamId() != null) {
            player.setTeamId(playerRequest.getTeamId());
        }
        if (playerRequest.getFirstName() != null) {
            player.setFirstName(playerRequest.getFirstName());
        }
        if (playerRequest.getLastName() != null) {
            player.setLastName(playerRequest.getLastName());
        }
        if (playerRequest.getBirthDate() != null) {
            player.setBirthDate(playerRequest.getBirthDate());
        }
        if (playerRequest.getCareerStart() != null) {
            player.setCareerStart(playerRequest.getCareerStart());
        }

        return PlayerMapper.MAPPER.playerToPlayerResponse(playerRepository.save(player));
    }

    @Override
    public PlayerResponse deletePlayer(Long id) {
        Player player = playerRepository.findById(id).orElseThrow(() -> getServiceException(id));

        playerRepository.delete(player);

        return PlayerMapper.MAPPER.playerToPlayerResponse(player);
    }

    private ServiceException getServiceException(Long id) {
        String message = "The player with ID = " + id + " does not exist";
        log.error(message);
        return new ServiceException(message);
    }
}
