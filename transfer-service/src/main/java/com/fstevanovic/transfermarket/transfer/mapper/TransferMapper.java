package com.fstevanovic.transfermarket.transfer.mapper;

import com.fstevanovic.transfermarket.transfer.domain.Transfer;
import com.fstevanovic.transfermarket.transfer.model.TransferRequest;
import com.fstevanovic.transfermarket.transfer.model.TransferResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TransferMapper {

    /** The fee and the (defaulted) date are decided by the service, not taken from the request. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "transferFee", ignore = true)
    @Mapping(target = "transferDate", ignore = true)
    Transfer toEntity(TransferRequest request);

    TransferResponse toResponse(Transfer transfer);
}
