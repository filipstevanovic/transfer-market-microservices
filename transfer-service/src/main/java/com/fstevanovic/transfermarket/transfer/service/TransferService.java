package com.fstevanovic.transfermarket.transfer.service;

import com.fstevanovic.transfermarket.transfer.client.PlayerClient;
import com.fstevanovic.transfermarket.transfer.client.PlayerView;
import com.fstevanovic.transfermarket.transfer.client.TeamClient;
import com.fstevanovic.transfermarket.transfer.client.TeamView;
import com.fstevanovic.transfermarket.transfer.domain.Transfer;
import com.fstevanovic.transfermarket.transfer.exception.ServiceException;
import com.fstevanovic.transfermarket.transfer.mapper.TransferMapper;
import com.fstevanovic.transfermarket.transfer.model.PlayerTransferResponse;
import com.fstevanovic.transfermarket.transfer.model.TransferRequest;
import com.fstevanovic.transfermarket.transfer.model.TransferResponse;
import com.fstevanovic.transfermarket.transfer.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferService {

    private static final BigDecimal FEE_PER_MONTH_OF_EXPERIENCE = BigDecimal.valueOf(100_000);

    private final TransferRepository transferRepository;
    private final TransferMapper transferMapper;
    private final PlayerClient playerClient;
    private final TeamClient teamClient;
    private final Clock clock;

    /**
     * Prices the transfer, records it and moves the player to the new team.
     * <p>
     * There is no distributed transaction across the services, so the order matters: everything is
     * validated first, the local write is made next, and the remote call that changes the player
     * comes <em>last</em>. If that call fails, the exception rolls the local write back, so a failed
     * transfer leaves no record behind. The remaining gap is a failure after the player service has
     * answered but before this transaction commits; closing it needs an outbox or a saga.
     */
    @Transactional
    public TransferResponse createTransfer(TransferRequest request) {
        if (request.teamIdFrom().equals(request.teamIdTo())) {
            throw ServiceException.badRequest("The source and destination teams must differ");
        }

        PlayerView player = playerClient.getPlayer(request.playerId());
        if (!request.teamIdFrom().equals(player.teamId())) {
            throw ServiceException.conflict("The player does not play for the team with ID = " + request.teamIdFrom());
        }
        TeamView from = teamClient.getTeam(request.teamIdFrom());
        teamClient.getTeam(request.teamIdTo());

        LocalDate transferDate = request.transferDate() != null ? request.transferDate() : LocalDate.now(clock);

        Transfer transfer = transferMapper.toEntity(request);
        transfer.setTransferDate(transferDate);
        transfer.setTransferFee(calculateFee(player, from, transferDate));
        transfer = transferRepository.saveAndFlush(transfer);

        playerClient.moveToTeam(request.playerId(), request.teamIdTo());
        log.info("Transfer {} created: player {} from team {} to team {}", transfer.getId(), request.playerId(),
                request.teamIdFrom(), request.teamIdTo());

        return transferMapper.toResponse(transfer);
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransferDetails(Long id) {
        return transferMapper.toResponse(transferRepository.findById(id)
                .orElseThrow(() -> ServiceException.notFound("The transfer with ID = " + id + " does not exist")));
    }

    /** The teams a player moved to, newest first. Each team is looked up once. */
    @Transactional(readOnly = true)
    public List<PlayerTransferResponse> getPlayerTransfers(Long playerId) {
        Map<Long, String> teamNames = new HashMap<>();

        return transferRepository.findAllByPlayerIdOrderByIdDesc(playerId).stream()
                .map(transfer -> new PlayerTransferResponse(
                        transfer.getTeamIdTo(),
                        teamNames.computeIfAbsent(transfer.getTeamIdTo(), this::teamName),
                        transfer.getTransferDate()))
                .toList();
    }

    private String teamName(Long teamId) {
        try {
            return teamClient.getTeam(teamId).name();
        } catch (ServiceException e) {
            if (e.getStatus().is4xxClientError()) {
                // The team was deleted since: its history must stay readable.
                return "Unknown team (" + teamId + ")";
            }
            throw e;
        }
    }

    /**
     * Fee = months of experience x 100,000 / age in years, plus the commission of the selling team.
     */
    private BigDecimal calculateFee(PlayerView player, TeamView sellingTeam, LocalDate transferDate) {
        if (player.careerStart() == null || player.birthDate() == null) {
            throw ServiceException.badRequest("Not enough data (career start and birth date are required)");
        }

        long age = ChronoUnit.YEARS.between(player.birthDate(), transferDate);
        long experienceMonths = ChronoUnit.MONTHS.between(player.careerStart(), transferDate);
        if (age < 1) {
            throw ServiceException.badRequest("The player must be at least one year old on the transfer date");
        }
        if (experienceMonths < 0) {
            throw ServiceException.badRequest("The transfer date is before the start of the player's career");
        }

        BigDecimal baseFee = FEE_PER_MONTH_OF_EXPERIENCE.multiply(BigDecimal.valueOf(experienceMonths))
                .divide(BigDecimal.valueOf(age), 2, RoundingMode.HALF_UP);
        BigDecimal commission = baseFee.multiply(sellingTeam.teamCommissionPercentage())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        log.info("Player {} {}: age {}, experience {} months", player.firstName(), player.lastName(), age,
                experienceMonths);
        return baseFee.add(commission);
    }
}
