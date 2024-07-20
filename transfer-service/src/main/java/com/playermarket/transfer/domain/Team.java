package com.playermarket.transfer.domain;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Team {

    private Long id;
    private String name;
    private BigDecimal teamCommissionPercentage;
}