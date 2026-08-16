package com.example.habitai.controller;

import com.example.habitai.dto.HabitRequest;
import com.example.habitai.dto.HabitResponse;
import com.example.habitai.entity.Habit;
import com.example.habitai.service.HabitService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;
import com.example.habitai.repository.UserRepository;

@RestController
@RequestMapping("/api/habits")
public class HabitController {

    private final HabitService habitService;
    private final UserRepository userRepository;

    public HabitController(HabitService habitService, UserRepository userRepository) {
        this.habitService = habitService;
        this.userRepository = userRepository;
    }

    private Long getUserId(UserDetails userDetails) {
        // In a real application, you would fetch the User entity from the database
        // using the email (username) from userDetails and return its ID.
        // For now, let's assume the username is the ID for simplicity or fetch it from a custom UserDetails implementation.
        // Example: return userService.findByEmail(userDetails.getUsername()).getId();
        // The following line should be replaced with actual user fetching logic.
        return userRepository.findByEmail(userDetails.getUsername())
                .map(com.example.habitai.entity.User::getId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @GetMapping
    public ResponseEntity<List<HabitResponse>> getAllHabits(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        List<HabitResponse> habits = habitService.getAllHabits(userId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(habits);
    }

    @GetMapping("/{id}")
    public ResponseEntity<HabitResponse> getHabitById(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return habitService.getHabitById(id, userId)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<HabitResponse> createHabit(@RequestBody HabitRequest habitRequest, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Habit habit = Habit.builder().title(habitRequest.getTitle()).build();
        Habit createdHabit = habitService.createHabit(habit, userId);
        return ResponseEntity.ok(convertToDto(createdHabit));
    }

    @PutMapping("/{id}")
    public ResponseEntity<HabitResponse> updateHabit(@PathVariable Long id, @RequestBody HabitRequest habitRequest, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Habit updatedHabit = Habit.builder().title(habitRequest.getTitle()).build();
        return habitService.updateHabit(id, updatedHabit, userId)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteHabit(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        if (habitService.deleteHabit(id, userId)) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/checkin")
    public ResponseEntity<HabitResponse> checkInHabit(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return habitService.checkInHabit(id, userId)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private HabitResponse convertToDto(Habit habit) {
        return new HabitResponse(habit.getId(), habit.getTitle(), habit.getStreak(), habit.isDoneToday());
    }
}
