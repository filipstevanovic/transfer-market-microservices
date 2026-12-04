package com.fstevanovic.transfermarket.transfer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long playerId;
    @Column(nullable = false)
    private Long teamIdFrom;
    @Column(nullable = false)
    private Long teamIdTo;
    @Column(nullable = false)
    private BigDecimal transferFee;
    @Column(nullable = false)
    private LocalDate transferDate;
}
