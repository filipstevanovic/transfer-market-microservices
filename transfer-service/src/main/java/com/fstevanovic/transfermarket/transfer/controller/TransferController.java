package com.fstevanovic.transfermarket.transfer.controller;

import com.fstevanovic.transfermarket.transfer.model.PlayerTransferResponse;
import com.fstevanovic.transfermarket.transfer.model.TransferRequest;
import com.fstevanovic.transfermarket.transfer.model.TransferResponse;
import com.fstevanovic.transfermarket.transfer.service.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Implements the interface generated from {@code rest-api.yaml}; errors are handled centrally. */
@RestController
@RequiredArgsConstructor
public class TransferController implements TransferApi {

    private final TransferService transferService;

    @Override
    public ResponseEntity<TransferResponse> createTransfer(TransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transferService.createTransfer(request));
    }

    @Override
    public ResponseEntity<TransferResponse> getTransferDetails(Long id) {
        return ResponseEntity.ok(transferService.getTransferDetails(id));
    }

    @Override
    public ResponseEntity<List<PlayerTransferResponse>> getPlayerTransfers(Long id) {
        return ResponseEntity.ok(transferService.getPlayerTransfers(id));
    }
}
