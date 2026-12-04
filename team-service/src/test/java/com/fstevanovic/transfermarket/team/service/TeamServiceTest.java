package com.fstevanovic.transfermarket.team.service;

import com.fstevanovic.transfermarket.team.domain.Team;
import com.fstevanovic.transfermarket.team.exception.ServiceException;
import com.fstevanovic.transfermarket.team.mapper.TeamMapperImpl;
import com.fstevanovic.transfermarket.team.model.TeamRequest;
import com.fstevanovic.transfermarket.team.model.TeamResponse;
import com.fstevanovic.transfermarket.team.model.TeamUpdateRequest;
import com.fstevanovic.transfermarket.team.repository.TeamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeamServiceTest {

    @Mock
    private TeamRepository teamRepository;

    private TeamService service;

    @BeforeEach
    void setUp() {
        service = new TeamService(teamRepository, new TeamMapperImpl());
    }

    private static Team team(long id, String name, String commission) {
        Team team = new Team();
        team.setId(id);
        team.setName(name);
        team.setTeamCommissionPercentage(new BigDecimal(commission));
        return team;
    }

    @Test
    void createSavesAndReturnsTheTeam() {
        when(teamRepository.save(any(Team.class))).thenAnswer(call -> {
            Team saved = call.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        TeamResponse response = service.createTeam(new TeamRequest("Reds", new BigDecimal("12.5")));

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.name()).isEqualTo("Reds");
        assertThat(response.teamCommissionPercentage()).isEqualByComparingTo("12.5");
    }

    @Test
    void getReturnsTheTeam() {
        when(teamRepository.findById(1L)).thenReturn(Optional.of(team(1, "Reds", "10")));

        assertThat(service.getTeamDetails(1L).name()).isEqualTo("Reds");
    }

    @Test
    void getOfAMissingTeamIsNotFound() {
        when(teamRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTeamDetails(9L))
                .isInstanceOfSatisfying(ServiceException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(e.getMessage()).isEqualTo("The team with ID = 9 does not exist");
                });
    }

    @Test
    void updateChangesOnlyTheGivenFields() {
        Team existing = team(1, "Reds", "10");
        when(teamRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(teamRepository.save(existing)).thenReturn(existing);

        TeamResponse response = service.updateTeam(1L, new TeamUpdateRequest(null, new BigDecimal("20")));

        assertThat(response.name()).isEqualTo("Reds");
        assertThat(response.teamCommissionPercentage()).isEqualByComparingTo("20");
    }

    @Test
    void updateCanRenameWithoutTouchingTheCommission() {
        Team existing = team(1, "Reds", "10");
        when(teamRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(teamRepository.save(existing)).thenReturn(existing);

        TeamResponse response = service.updateTeam(1L, new TeamUpdateRequest("Blues", null));

        assertThat(response.name()).isEqualTo("Blues");
        assertThat(response.teamCommissionPercentage()).isEqualByComparingTo("10");
    }

    @Test
    void updateOfAMissingTeamIsNotFound() {
        when(teamRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateTeam(9L, new TeamUpdateRequest("x", null)))
                .isInstanceOf(ServiceException.class);
    }

    @Test
    void deleteRemovesAndReturnsTheTeam() {
        Team existing = team(1, "Reds", "10");
        when(teamRepository.findById(1L)).thenReturn(Optional.of(existing));

        assertThat(service.deleteTeam(1L).name()).isEqualTo("Reds");
        verify(teamRepository).delete(existing);
    }
}
