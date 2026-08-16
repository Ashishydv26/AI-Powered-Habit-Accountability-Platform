package com.example.habitai.service;

import com.example.habitai.entity.Badge;
import com.example.habitai.entity.User;
import com.example.habitai.entity.UserBadge;
import com.example.habitai.repository.BadgeRepository;
import com.example.habitai.repository.UserBadgeRepository;
import com.example.habitai.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BadgeService {

    private final BadgeRepository badgeRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final UserRepository userRepository;

    public BadgeService(BadgeRepository badgeRepository, UserBadgeRepository userBadgeRepository, UserRepository userRepository) {
        this.badgeRepository = badgeRepository;
        this.userBadgeRepository = userBadgeRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void awardBadge(Long userId, String criteria) {
        Optional<User> userOptional = userRepository.findById(userId);
        if (userOptional.isEmpty()) {
            throw new RuntimeException("User not found");
        }
        User user = userOptional.get();

        Optional<Badge> badgeOptional = badgeRepository.findByCriteria(criteria);
        if (badgeOptional.isEmpty()) {
            System.out.println("No badge found for criteria: " + criteria);
            return; // No badge defined for this criteria
        }
        Badge badge = badgeOptional.get();

        // Check if the user already has this badge
        if (userBadgeRepository.findByUserIdAndBadgeId(userId, badge.getId()).isEmpty()) {
            UserBadge userBadge = UserBadge.builder()
                    .user(user)
                    .badge(badge)
                    .build();
            userBadgeRepository.save(userBadge);
            System.out.println("Awarded badge '" + badge.getName() + "' to user " + user.getName());
            // TODO: Potentially send a notification to the user
        }
    }

    public List<Badge> getUserBadges(Long userId) {
        return userBadgeRepository.findByUserId(userId).stream()
                .map(UserBadge::getBadge)
                .collect(Collectors.toList());
    }

    // Method to create predefined badges (can be called on startup)
    @Transactional
    public void createPredefinedBadges() {
        if (badgeRepository.findByName("First Check-in").isEmpty()) {
            badgeRepository.save(Badge.builder()
                    .name("First Check-in")
                    .description("Completed your first habit check-in!")
                    .criteria("CHECKIN_1")
                    .build());
        }
        if (badgeRepository.findByName("Streak Starter").isEmpty()) {
            badgeRepository.save(Badge.builder()
                    .name("Streak Starter")
                    .description("Achieved a 5-day streak on any habit.")
                    .criteria("STREAK_5")
                    .build());
        }
        // Add more predefined badges as needed
    }
}
