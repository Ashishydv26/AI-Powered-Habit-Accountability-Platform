package com.example.habitai.controller;

import com.example.habitai.service.HabitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import com.example.habitai.repository.UserRepository;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final HabitService habitService;
    private final UserRepository userRepository;
    private static final Logger logger = LoggerFactory.getLogger(AiController.class);

    public AiController(HabitService habitService, UserRepository userRepository) {
        this.habitService = habitService;
        this.userRepository = userRepository;
    }

    private Long getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .map(com.example.habitai.entity.User::getId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @GetMapping("/motivational-message")
    public Mono<ResponseEntity<String>> getMotivationalMessage(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return habitService.getDailyMotivationalMessage(userId)
                .map(message -> {
                    // Log the AI response for debugging
                    logger.info("Motivational message for user {}: {}", userDetails.getUsername(), message);
                    return ResponseEntity.ok(message);
                })
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }
}
