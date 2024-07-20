package com.playermarket.transfer.service;

import com.playermarket.transfer.model.PlayerTransferResponse;
import com.playermarket.transfer.model.TransferRequest;
import com.playermarket.transfer.model.TransferResponse;

import java.util.List;

public interface TransferService {

    TransferResponse createTransfer(TransferRequest transferRequest);

    TransferResponse getTransferDetails(Long id);

    List<PlayerTransferResponse> getPlayerTeams(Long id);
}
