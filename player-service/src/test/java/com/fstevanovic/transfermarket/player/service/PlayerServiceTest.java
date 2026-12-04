package com.fstevanovic.transfermarket.player.service;

import com.fstevanovic.transfermarket.player.domain.Player;
import com.fstevanovic.transfermarket.player.exception.ServiceException;
import com.fstevanovic.transfermarket.player.mapper.PlayerMapperImpl;
import com.fstevanovic.transfermarket.player.model.PlayerOverview;
import com.fstevanovic.transfermarket.player.model.PlayerRequest;
import com.fstevanovic.transfermarket.player.model.PlayerResponse;
import com.fstevanovic.transfermarket.player.model.PlayerUpdateRequest;
import com.fstevanovic.transfermarket.player.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlayerServiceTest {

    private static final LocalDate BORN = LocalDate.of(1995, 5, 5);
    private static final LocalDate CAREER = LocalDate.of(2013, 1, 1);

    @Mock
    private PlayerRepository playerRepository;

    private PlayerService service;

    @BeforeEach
    void setUp() {
        service = new PlayerService(playerRepository, new PlayerMapperImpl());
    }

    private static Player player(long id, long teamId) {
        Player player = new Player();
        player.setId(id);
        player.setTeamId(teamId);
        player.setFirstName("Ada");
        player.setLastName("Lovelace");
        player.setBirthDate(BORN);
        player.setCareerStart(CAREER);
        return player;
    }

    @Test
    void listReturnsOverviews() {
        when(playerRepository.findAll()).thenReturn(List.of(player(1, 10), player(2, 20)));

        List<PlayerOverview> overviews = service.getPlayers();

        assertThat(overviews).extracting(PlayerOverview::id).containsExactly(1L, 2L);
        assertThat(overviews.get(1).teamId()).isEqualTo(20L);
    }

    @Test
    void createSavesAndReturnsThePlayer() {
        when(playerRepository.save(any(Player.class))).thenAnswer(call -> {
            Player saved = call.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        PlayerResponse response = service.createPlayer(new PlayerRequest(10L, "Ada", "Lovelace", BORN, CAREER));

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.teamId()).isEqualTo(10L);
        assertThat(response.birthDate()).isEqualTo(BORN);
    }

    @Test
    void getOfAMissingPlayerIsNotFound() {
        when(playerRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPlayerDetails(9L))
                .isInstanceOfSatisfying(ServiceException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(e.getMessage()).isEqualTo("The player with ID = 9 does not exist");
                });
    }

    @Test
    void getReturnsThePlayer() {
        when(playerRepository.findById(1L)).thenReturn(Optional.of(player(1, 10)));

        assertThat(service.getPlayerDetails(1L).lastName()).isEqualTo("Lovelace");
    }

    @Test
    void updateWithOnlyATeamMovesThePlayerAndKeepsTheRest() {
        Player existing = player(1, 10);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(playerRepository.save(existing)).thenReturn(existing);

        PlayerResponse response = service.updatePlayer(1L, new PlayerUpdateRequest(20L, null, null, null, null));

        assertThat(response.teamId()).isEqualTo(20L);
        assertThat(response.firstName()).isEqualTo("Ada");
        assertThat(response.birthDate()).isEqualTo(BORN);
    }

    @Test
    void updateCanChangeEveryField() {
        Player existing = player(1, 10);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(playerRepository.save(existing)).thenReturn(existing);

        PlayerResponse response = service.updatePlayer(1L, new PlayerUpdateRequest(
                30L, "Grace", "Hopper", LocalDate.of(1990, 1, 1), LocalDate.of(2010, 1, 1)));

        assertThat(response).isEqualTo(new PlayerResponse(
                1L, 30L, "Grace", "Hopper", LocalDate.of(1990, 1, 1), LocalDate.of(2010, 1, 1)));
    }

    @Test
    void updateOfAMissingPlayerIsNotFound() {
        when(playerRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updatePlayer(9L, new PlayerUpdateRequest(1L, null, null, null, null)))
                .isInstanceOf(ServiceException.class);
    }

    @Test
    void deleteRemovesAndReturnsThePlayer() {
        Player existing = player(1, 10);
        when(playerRepository.findById(1L)).thenReturn(Optional.of(existing));

        assertThat(service.deletePlayer(1L).id()).isEqualTo(1L);
        verify(playerRepository).delete(existing);
    }
}
