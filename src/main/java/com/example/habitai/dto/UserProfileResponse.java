package com.example.habitai.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private Long id;
    private String name;
    private String email;
    private int xpPoints;
    private int level;
    private List<HabitResponse> habits;
    private List<BadgeResponse> badges;
    // Placeholder for future features
    // private List<FriendResponse> friends;
}
