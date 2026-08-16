package com.example.habitai.service;

import com.example.habitai.dto.BadgeResponse;
import com.example.habitai.dto.HabitResponse;
import com.example.habitai.dto.LeaderboardEntry;
import com.example.habitai.dto.UserProfileResponse;
import com.example.habitai.entity.Habit;
import com.example.habitai.entity.Role;
import com.example.habitai.entity.User;
import com.example.habitai.entity.VerificationToken;
import com.example.habitai.entity.Experience;
import com.example.habitai.repository.RoleRepository;
import com.example.habitai.repository.UserRepository;
import com.example.habitai.repository.VerificationTokenRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final VerificationTokenRepository verificationTokenRepository;
    private final HabitService habitService;
    private final ExperienceService experienceService;
    private final BadgeService badgeService;
    private final CustomUserDetailsService customUserDetailsService;

    public UserService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                       EmailService emailService, VerificationTokenRepository verificationTokenRepository, HabitService habitService,
                       ExperienceService experienceService, BadgeService badgeService, CustomUserDetailsService customUserDetailsService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.verificationTokenRepository = verificationTokenRepository;
        this.habitService = habitService;
        this.experienceService = experienceService;
        this.badgeService = badgeService;
        this.customUserDetailsService = customUserDetailsService;
    }

    public User register(String name, String email, String password, String appBaseUrl) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new RuntimeException("User with this email already exists");
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new RuntimeException("ROLE_USER not found"));

        User user = User.builder()
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(password))
                .roles(Collections.singleton(userRole))
                .enabled(false)
                .build();
        User savedUser = userRepository.save(user);

        String token = UUID.randomUUID().toString();
        VerificationToken verificationToken = VerificationToken.builder()
                .token(token)
                .user(savedUser)
                .expiryDate(Instant.now().plusSeconds(24 * 3600)) // 24 hours expiry
                .build();
        verificationTokenRepository.save(verificationToken);

        emailService.sendVerificationEmail(savedUser, token, appBaseUrl);

        return savedUser;
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found with email: " + email));
    }

    public boolean verifyToken(String token) {
        Optional<VerificationToken> optionalToken = verificationTokenRepository.findByToken(token);
        if (optionalToken.isEmpty()) {
            return false;
        }

        VerificationToken verificationToken = optionalToken.get();
        if (verificationToken.getExpiryDate().isBefore(Instant.now())) {
            verificationTokenRepository.delete(verificationToken);
            return false;
        }

        User user = verificationToken.getUser();
        user.setEnabled(true);
        userRepository.save(user);
        verificationTokenRepository.delete(verificationToken);
        return true;
    }

    public Optional<UserProfileResponse> getUserProfile(Long userId) {
        return userRepository.findById(userId)
                .map(user -> {
                    List<HabitResponse> habitResponses = habitService.getAllHabits(userId).stream()
                            .map(habit -> new HabitResponse(habit.getId(), habit.getTitle(), habit.getStreak(), habit.isDoneToday()))
                            .collect(Collectors.toList());
                    
                    int xpPoints = 0;
                    int level = 1;
                    Optional<Experience> userExperience = experienceService.getUserExperience(userId);
                    if (userExperience.isPresent()) {
                        xpPoints = userExperience.get().getXpPoints();
                        level = userExperience.get().getLevel();
                    }

                    List<BadgeResponse> badgeResponses = badgeService.getUserBadges(userId).stream()
                            .map(badge -> new BadgeResponse(badge.getId(), badge.getName(), badge.getDescription()))
                            .collect(Collectors.toList());

                    return new UserProfileResponse(user.getId(), user.getName(), user.getEmail(), xpPoints, level, habitResponses, badgeResponses);
                });
    }

    public List<LeaderboardEntry> getGlobalLeaderboard() {
        return userRepository.findAll().stream()
                .map(user -> {
                    List<Habit> habits = habitService.getAllHabits(user.getId());
                    int totalStreak = habits.stream().mapToInt(Habit::getStreak).sum();
                    return new LeaderboardEntry(user.getId(), user.getName(), totalStreak, habits.size());
                })
                .sorted((e1, e2) -> Integer.compare(e2.getTotalStreak(), e1.getTotalStreak()))
                .collect(Collectors.toList());
    }
}
