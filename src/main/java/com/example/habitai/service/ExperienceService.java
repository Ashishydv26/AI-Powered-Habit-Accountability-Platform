package com.example.habitai.service;

import com.example.habitai.entity.Experience;
import com.example.habitai.entity.User;
import com.example.habitai.repository.ExperienceRepository;
import com.example.habitai.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ExperienceService {

    private final ExperienceRepository experienceRepository;
    private final UserRepository userRepository;

    private static final int XP_PER_LEVEL = 100; // Example: 100 XP to level up

    public ExperienceService(ExperienceRepository experienceRepository, UserRepository userRepository) {
        this.experienceRepository = experienceRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Experience addXp(Long userId, int points) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Experience experience = experienceRepository.findByUserId(userId)
                .orElseGet(() -> createInitialExperience(user));

        experience.setXpPoints(experience.getXpPoints() + points);
        updateLevel(experience);
        return experienceRepository.save(experience);
    }

    private Experience createInitialExperience(User user) {
        return Experience.builder()
                .user(user)
                .xpPoints(0)
                .level(1)
                .build();
    }

    private void updateLevel(Experience experience) {
        int currentLevel = experience.getLevel();
        int currentXp = experience.getXpPoints();

        while (currentXp >= XP_PER_LEVEL * currentLevel) {
            currentXp -= XP_PER_LEVEL * currentLevel; // Deduct XP required for current level
            currentLevel++;
            experience.setLevel(currentLevel);
            experience.setXpPoints(currentXp);
        }
    }

    public Optional<Experience> getUserExperience(Long userId) {
        return experienceRepository.findByUserId(userId);
    }
}
