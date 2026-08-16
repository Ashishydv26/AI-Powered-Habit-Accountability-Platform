package com.example.habitai.dto;

import com.example.habitai.entity.Challenge;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChallengeResponse {
    private Long id;
    private Long challengerId;
    private String challengerName;
    private Long challengedId;
    private String challengedName;
    private String description;
    private Instant startDate;
    private Instant endDate;
    private Challenge.ChallengeStatus status;
}
