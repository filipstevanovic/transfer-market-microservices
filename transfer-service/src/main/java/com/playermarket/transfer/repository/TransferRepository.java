package com.playermarket.transfer.repository;

import com.playermarket.transfer.domain.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, Long> {
    List<Transfer> findAllByPlayerIdOrderByIdDesc(Long id);
}
