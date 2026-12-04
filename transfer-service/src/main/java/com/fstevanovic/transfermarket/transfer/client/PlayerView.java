package com.fstevanovic.transfermarket.transfer.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

/** The part of the player service's response this service needs. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerView(Long id, Long teamId, String firstName, String lastName, LocalDate birthDate,
                         LocalDate careerStart) {
}
