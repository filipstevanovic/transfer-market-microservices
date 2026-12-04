package com.fstevanovic.transfermarket.transfer.service;

import com.fstevanovic.transfermarket.transfer.client.PlayerClient;
import com.fstevanovic.transfermarket.transfer.client.PlayerView;
import com.fstevanovic.transfermarket.transfer.client.TeamClient;
import com.fstevanovic.transfermarket.transfer.client.TeamView;
import com.fstevanovic.transfermarket.transfer.domain.Transfer;
import com.fstevanovic.transfermarket.transfer.exception.ServiceException;
import com.fstevanovic.transfermarket.transfer.mapper.TransferMapperImpl;
import com.fstevanovic.transfermarket.transfer.model.PlayerTransferResponse;
import com.fstevanovic.transfermarket.transfer.model.TransferRequest;
import com.fstevanovic.transfermarket.transfer.model.TransferResponse;
import com.fstevanovic.transfermarket.transfer.repository.TransferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2025, 1, 1);
    private static final LocalDate BORN = LocalDate.of(1995, 5, 5);
    private static final LocalDate CAREER_START = LocalDate.of(2013, 1, 1);

    @Mock
    private TransferRepository transferRepository;
    @Mock
    private PlayerClient playerClient;
    @Mock
    private TeamClient teamClient;

    private TransferService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new TransferService(transferRepository, new TransferMapperImpl(), playerClient, teamClient, clock);
    }

    private static PlayerView player(long teamId, LocalDate born, LocalDate careerStart) {
        return new PlayerView(1L, teamId, "Ada", "Lovelace", born, careerStart);
    }

    private static TeamView team(long id, String name, String commission) {
        return new TeamView(id, name, new BigDecimal(commission));
    }

    private void happyPath() {
        when(playerClient.getPlayer(1L)).thenReturn(player(10L, BORN, CAREER_START));
        when(teamClient.getTeam(10L)).thenReturn(team(10, "Reds", "10"));
        when(teamClient.getTeam(20L)).thenReturn(team(20, "Blues", "5"));
        when(transferRepository.saveAndFlush(any(Transfer.class))).thenAnswer(call -> {
            Transfer saved = call.getArgument(0);
            saved.setId(100L);
            return saved;
        });
    }

    @Test
    void feeIsExperienceOverAgePlusTheSellingTeamsCommission() {
        happyPath();

        TransferResponse response = service.createTransfer(new TransferRequest(1L, 10L, 20L, TODAY));

        // age 29, 144 months of experience: 144 * 100000 / 29 = 496551.72; + 10% = 546206.89
        assertThat(response.transferFee()).isEqualByComparingTo("546206.89");
        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.teamIdFrom()).isEqualTo(10L);
        assertThat(response.teamIdTo()).isEqualTo(20L);
        assertThat(response.transferDate()).isEqualTo(TODAY);
    }

    @Test
    void transferDateDefaultsToToday() {
        happyPath();

        TransferResponse response = service.createTransfer(new TransferRequest(1L, 10L, 20L, null));

        assertThat(response.transferDate()).isEqualTo(TODAY);
    }

    @Test
    void theTransferIsSavedBeforeThePlayerIsMoved() {
        happyPath();

        service.createTransfer(new TransferRequest(1L, 10L, 20L, TODAY));

        InOrder order = inOrder(transferRepository, playerClient);
        order.verify(transferRepository).saveAndFlush(any(Transfer.class));
        order.verify(playerClient).moveToTeam(1L, 20L);
    }

    @Test
    void whenMovingThePlayerFailsTheExceptionPropagatesSoTheTransactionRollsBack() {
        happyPath();
        org.mockito.Mockito.doThrow(ServiceException.dependencyUnavailable("The player service is unavailable"))
                .when(playerClient).moveToTeam(1L, 20L);

        assertThatThrownBy(() -> service.createTransfer(new TransferRequest(1L, 10L, 20L, TODAY)))
                .isInstanceOfSatisfying(ServiceException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void sameSourceAndDestinationIsRejectedBeforeAnyCall() {
        assertThatThrownBy(() -> service.createTransfer(new TransferRequest(1L, 10L, 10L, TODAY)))
                .isInstanceOfSatisfying(ServiceException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        org.mockito.Mockito.verifyNoInteractions(playerClient, teamClient, transferRepository);
    }

    @Test
    void playerWhoDoesNotPlayForTheSourceTeamIsAConflict() {
        when(playerClient.getPlayer(1L)).thenReturn(player(99L, BORN, CAREER_START));

        assertThatThrownBy(() -> service.createTransfer(new TransferRequest(1L, 10L, 20L, TODAY)))
                .isInstanceOfSatisfying(ServiceException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(transferRepository, never()).saveAndFlush(any());
    }

    @Test
    void unknownDestinationTeamIsNotFoundAndNothingIsSaved() {
        when(playerClient.getPlayer(1L)).thenReturn(player(10L, BORN, CAREER_START));
        when(teamClient.getTeam(10L)).thenReturn(team(10, "Reds", "10"));
        when(teamClient.getTeam(20L)).thenThrow(ServiceException.notFound("The team with ID = 20 does not exist"));

        assertThatThrownBy(() -> service.createTransfer(new TransferRequest(1L, 10L, 20L, TODAY)))
                .isInstanceOfSatisfying(ServiceException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(transferRepository, never()).saveAndFlush(any());
        verify(playerClient, never()).moveToTeam(any(), any());
    }

    @Test
    void playerWithoutCareerDataIsRejected() {
        when(playerClient.getPlayer(1L)).thenReturn(player(10L, null, CAREER_START));
        when(teamClient.getTeam(any())).thenReturn(team(10, "Reds", "10"));

        assertThatThrownBy(() -> service.createTransfer(new TransferRequest(1L, 10L, 20L, TODAY)))
                .hasMessageContaining("Not enough data");
    }

    @Test
    void playerUnderOneYearOldIsRejectedInsteadOfDividingByZero() {
        when(playerClient.getPlayer(1L)).thenReturn(player(10L, TODAY.minusMonths(6), TODAY.minusMonths(3)));
        when(teamClient.getTeam(any())).thenReturn(team(10, "Reds", "10"));

        assertThatThrownBy(() -> service.createTransfer(new TransferRequest(1L, 10L, 20L, TODAY)))
                .hasMessageContaining("at least one year old");
    }

    @Test
    void transferDateBeforeTheCareerStartIsRejected() {
        when(playerClient.getPlayer(1L)).thenReturn(player(10L, BORN, CAREER_START));
        when(teamClient.getTeam(any())).thenReturn(team(10, "Reds", "10"));

        assertThatThrownBy(() -> service.createTransfer(
                new TransferRequest(1L, 10L, 20L, LocalDate.of(2012, 1, 1))))
                .hasMessageContaining("before the start");
    }

    @Test
    void getTransferDetails() {
        Transfer transfer = new Transfer();
        transfer.setId(3L);
        transfer.setPlayerId(1L);
        transfer.setTransferFee(new BigDecimal("1.00"));
        when(transferRepository.findById(3L)).thenReturn(Optional.of(transfer));

        assertThat(service.getTransferDetails(3L).playerId()).isEqualTo(1L);
    }

    @Test
    void getMissingTransferIsNotFound() {
        when(transferRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTransferDetails(3L))
                .isInstanceOfSatisfying(ServiceException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private static Transfer transferTo(long teamId, LocalDate date) {
        Transfer transfer = new Transfer();
        transfer.setTeamIdTo(teamId);
        transfer.setTransferDate(date);
        return transfer;
    }

    @Test
    void playerTransfersLookUpEachTeamOnce() {
        when(transferRepository.findAllByPlayerIdOrderByIdDesc(1L)).thenReturn(List.of(
                transferTo(20L, LocalDate.of(2025, 1, 1)),
                transferTo(10L, LocalDate.of(2020, 1, 1)),
                transferTo(20L, LocalDate.of(2018, 1, 1))));
        when(teamClient.getTeam(10L)).thenReturn(team(10, "Reds", "10"));
        when(teamClient.getTeam(20L)).thenReturn(team(20, "Blues", "5"));

        List<PlayerTransferResponse> history = service.getPlayerTransfers(1L);

        assertThat(history).extracting(PlayerTransferResponse::teamName).containsExactly("Blues", "Reds", "Blues");
        verify(teamClient, times(1)).getTeam(20L);
        verify(teamClient, times(1)).getTeam(10L);
    }

    @Test
    void historyStaysReadableWhenATeamWasDeleted() {
        when(transferRepository.findAllByPlayerIdOrderByIdDesc(1L))
                .thenReturn(List.of(transferTo(30L, TODAY)));
        when(teamClient.getTeam(30L)).thenThrow(ServiceException.notFound("gone"));

        assertThat(service.getPlayerTransfers(1L)).extracting(PlayerTransferResponse::teamName)
                .containsExactly("Unknown team (30)");
    }

    @Test
    void historyFailsWhenTheTeamServiceIsDown() {
        when(transferRepository.findAllByPlayerIdOrderByIdDesc(1L))
                .thenReturn(List.of(transferTo(30L, TODAY)));
        when(teamClient.getTeam(30L)).thenThrow(ServiceException.dependencyUnavailable("down"));

        assertThatThrownBy(() -> service.getPlayerTransfers(1L)).isInstanceOfSatisfying(ServiceException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
