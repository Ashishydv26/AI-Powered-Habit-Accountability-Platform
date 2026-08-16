package com.example.habitai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChallengeRequest {
    private Long challengedUserId;
    private String description;
    private Instant startDate;
    private Instant endDate;
}
