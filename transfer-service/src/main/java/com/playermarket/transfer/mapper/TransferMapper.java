package com.playermarket.transfer.mapper;

import com.playermarket.transfer.domain.Transfer;
import com.playermarket.transfer.model.TransferRequest;
import com.playermarket.transfer.model.TransferResponse;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface TransferMapper {

    TransferMapper MAPPER = Mappers.getMapper(TransferMapper.class);

    Transfer transferRequestToTransfer(TransferRequest transferRequest);

    TransferResponse transferToTransferResponse(Transfer transfer);
}
