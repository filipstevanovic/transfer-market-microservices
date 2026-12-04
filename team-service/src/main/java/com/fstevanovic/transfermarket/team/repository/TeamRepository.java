package com.fstevanovic.transfermarket.team.repository;

import com.fstevanovic.transfermarket.team.domain.Team;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, Long> {
}
