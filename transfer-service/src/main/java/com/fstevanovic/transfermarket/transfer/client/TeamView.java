package com.fstevanovic.transfermarket.transfer.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** The part of the team service's response this service needs. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TeamView(Long id, String name, BigDecimal teamCommissionPercentage) {
}
