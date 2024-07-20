package com.playermarket.transfer.domain;

import lombok.Data;

import java.time.LocalDate;

@Data
public class Player {

    private Long id;
    private Long teamId;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private LocalDate careerStart;
}
