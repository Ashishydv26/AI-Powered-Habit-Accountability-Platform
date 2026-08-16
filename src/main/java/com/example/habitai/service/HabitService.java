package com.example.habitai.service;

import com.example.habitai.entity.CheckIn;
import com.example.habitai.entity.Habit;
import com.example.habitai.entity.User;
import com.example.habitai.repository.CheckInRepository;
import com.example.habitai.repository.HabitRepository;
import com.example.habitai.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class HabitService {

    private final HabitRepository habitRepository;
    private final CheckInRepository checkInRepository;
    private final UserRepository userRepository;
    private final GeminiService geminiService;
    private final ExperienceService experienceService;
    private final BadgeService badgeService;

    public HabitService(HabitRepository habitRepository, CheckInRepository checkInRepository, UserRepository userRepository, GeminiService geminiService, ExperienceService experienceService, BadgeService badgeService) {
        this.habitRepository = habitRepository;
        this.checkInRepository = checkInRepository;
        this.userRepository = userRepository;
        this.geminiService = geminiService;
        this.experienceService = experienceService;
        this.badgeService = badgeService;
    }

    public List<Habit> getAllHabits(Long userId) {
        return habitRepository.findByUserId(userId);
    }

    public Optional<Habit> getHabitById(Long habitId, Long userId) {
        return habitRepository.findById(habitId).filter(habit -> habit.getUser().getId().equals(userId));
    }

    public Habit createHabit(Habit habit, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        habit.setUser(user);
        return habitRepository.save(habit);
    }

    public Optional<Habit> updateHabit(Long habitId, Habit updatedHabit, Long userId) {
        return habitRepository.findById(habitId).map(habit -> {
            if (!habit.getUser().getId().equals(userId)) {
                return null; // Not authorized to update this habit
            }
            habit.setTitle(updatedHabit.getTitle());
            // You might want to update other fields here as well
            return habitRepository.save(habit);
        });
    }

    public boolean deleteHabit(Long habitId, Long userId) {
        return habitRepository.findById(habitId).map(habit -> {
            if (!habit.getUser().getId().equals(userId)) {
                return false; // Not authorized to delete this habit
            }
            habitRepository.delete(habit);
            return true;
        }).orElse(false);
    }

    @Transactional
    public Optional<Habit> checkInHabit(Long habitId, Long userId) {
        return habitRepository.findById(habitId).map(habit -> {
            if (!habit.getUser().getId().equals(userId)) {
                return null; // Not authorized to check in this habit
            }

            // Check if already checked in today
            ZonedDateTime now = ZonedDateTime.now(ZoneId.systemDefault());
            Instant startOfDay = now.toLocalDate().atStartOfDay(now.getZone()).toInstant();
            Instant endOfDay = now.toLocalDate().plusDays(1).atStartOfDay(now.getZone()).toInstant();

            Optional<CheckIn> existingCheckIn = checkInRepository.findByHabitIdAndUserIdAndCreatedAtBetween(
                    habitId, userId, startOfDay, endOfDay);

            if (existingCheckIn.isPresent()) {
                return habit; // Already checked in for today, no change
            }

            CheckIn newCheckIn = CheckIn.builder()
                    .habit(habit)
                    .user(habit.getUser())
                    .createdAt(Instant.now())
                    .build();
            checkInRepository.save(newCheckIn);

            // Award XP for check-in
            experienceService.addXp(userId, 10); // Award 10 XP for a successful check-in

            // Update streak logic
            habit.setDoneToday(true);
            // For simplicity, let's assume a daily streak. More complex logic can be added.
            habit.setStreak(habit.getStreak() + 1);
            habitRepository.save(habit);

            // Award badges based on criteria
            badgeService.awardBadge(userId, "CHECKIN_1");
            if (habit.getStreak() >= 5) {
                badgeService.awardBadge(userId, "STREAK_5");
            }

            return habit;
        });
    }

    public Mono<String> getDailyMotivationalMessage(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        List<Habit> habits = habitRepository.findByUserId(userId);
    
        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("Generate a short motivational message for the user based on their habit progress.\n");
        promptBuilder.append("User: ").append(user.getName()).append(" (Email: ").append(user.getEmail()).append(")\n");
    
        if (habits.isEmpty()) {
            // Encourage the user to start a habit
            promptBuilder.append("The user has no habits currently. Encourage them to start a new habit and stay motivated.\n");
        } else {
            promptBuilder.append("Habits:\n");
            habits.forEach(habit -> {
                promptBuilder.append("  - ").append(habit.getTitle())
                        .append(" (Streak: ").append(habit.getStreak())
                        .append(", Done Today: ").append(habit.isDoneToday()).append(")\n");
            });
        }
    
        promptBuilder.append("Make the message inspiring, positive, and concise.");
    
        return geminiService.getMotivationalMessage(user.getEmail(), promptBuilder.toString())
                .map(response -> {
                    if (response == null || response.getResponse() == null || response.getResponse().isEmpty()) {
                        return "Keep going! Every small step counts towards building great habits.";
                    }
                    return response.getResponse();
                });
    }
    

    public List<CheckIn> getCheckInsForHabit(Long habitId, Long userId) {
        return checkInRepository.findByHabitIdAndUserId(habitId, userId);
    }
}
