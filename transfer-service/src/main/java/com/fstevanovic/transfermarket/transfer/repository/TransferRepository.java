package com.fstevanovic.transfermarket.transfer.repository;

import com.fstevanovic.transfermarket.transfer.domain.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

    List<Transfer> findAllByPlayerIdOrderByIdDesc(Long playerId);
}
