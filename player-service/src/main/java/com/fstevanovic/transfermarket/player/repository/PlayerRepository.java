package com.fstevanovic.transfermarket.player.repository;

import com.fstevanovic.transfermarket.player.domain.Player;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRepository extends JpaRepository<Player, Long> {
}
