package com.playermarket.transfer.controller;

import com.playermarket.transfer.exception.ExceptionHandler;
import com.playermarket.transfer.model.PlayerTransferResponse;
import com.playermarket.transfer.model.TransferRequest;
import com.playermarket.transfer.model.TransferResponse;
import com.playermarket.transfer.service.TransferService;
import io.swagger.annotations.Api;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@Api("Set of endpoints for transfers REST service operations")
public class TransferApiImpl implements TransferApi {

    private final TransferService transferService;

    @Override
    public ResponseEntity<TransferResponse> createTransfer(TransferRequest transferRequest) {
        try {
            TransferResponse transferResponse = transferService.createTransfer(transferRequest);
            return ResponseEntity.ok(transferResponse);
        } catch (RuntimeException e) {
            return ExceptionHandler.getException(e);
        }
    }

    @Override
    public ResponseEntity<TransferResponse> getTransferDetails(Long id) {
        try {
            TransferResponse transferResponse = transferService.getTransferDetails(id);
            return ResponseEntity.ok(transferResponse);
        } catch (RuntimeException e) {
            return ExceptionHandler.getException(e);
        }
    }

    @Override
    public ResponseEntity<List<PlayerTransferResponse>> getPlayerTransfers(Long id) {
        try {
            List<PlayerTransferResponse> response = transferService.getPlayerTeams(id);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ExceptionHandler.getException(e);
        }
    }
}
