package com.example.habitai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChallengeProgressResponse {
    private Long challengeId;
    private Long userId;
    private String userName;
    private int currentStreak;
    private int totalCheckIns;
    // Add more fields for comparison as needed
}
