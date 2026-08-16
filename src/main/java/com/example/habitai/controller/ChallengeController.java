package com.example.habitai.controller;

import com.example.habitai.dto.ChallengeRequest;
import com.example.habitai.dto.ChallengeResponse;
import com.example.habitai.dto.ChallengeProgressResponse;
import com.example.habitai.entity.Challenge;
import com.example.habitai.repository.UserRepository;
import com.example.habitai.service.ChallengeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final ChallengeService challengeService;
    private final UserRepository userRepository;

    public ChallengeController(ChallengeService challengeService, UserRepository userRepository) {
        this.challengeService = challengeService;
        this.userRepository = userRepository;
    }

    private Long getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .map(com.example.habitai.entity.User::getId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @PostMapping
    public ResponseEntity<ChallengeResponse> createChallenge(@RequestBody ChallengeRequest request, @AuthenticationPrincipal UserDetails userDetails) {
        Long challengerId = getUserId(userDetails);
        Challenge challenge = challengeService.createChallenge(
                challengerId,
                request.getChallengedUserId(),
                request.getDescription(),
                request.getStartDate(),
                request.getEndDate()
        );
        return ResponseEntity.ok(convertToDto(challenge));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<ChallengeResponse> acceptChallenge(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long challengedUserId = getUserId(userDetails);
        return challengeService.acceptChallenge(id, challengedUserId)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<ChallengeResponse> declineChallenge(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long challengedUserId = getUserId(userDetails);
        return challengeService.declineChallenge(id, challengedUserId)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ChallengeResponse> completeChallenge(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        // Ensure the authenticated user is a participant or has authority to complete the challenge
        challengeService.getAllChallengesForUser(userId).stream()
                .filter(challenge -> challenge.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("User not authorized to complete this challenge or challenge not found"));

        return challengeService.completeChallenge(id)
                .map(this::convertToDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.badRequest().build()); // Or another appropriate error response
    }

    @GetMapping("/pending")
    public ResponseEntity<List<ChallengeResponse>> getPendingChallenges(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        List<ChallengeResponse> pendingChallenges = challengeService.getPendingChallengesForUser(userId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(pendingChallenges);
    }

    @GetMapping
    public ResponseEntity<List<ChallengeResponse>> getAllChallenges(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        List<ChallengeResponse> allChallenges = challengeService.getAllChallengesForUser(userId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(allChallenges);
    }

    @GetMapping("/{id}/progress")
    public ResponseEntity<List<ChallengeProgressResponse>> getChallengeProgress(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        // Ensure the authenticated user is a participant in the challenge
        Long userId = getUserId(userDetails);
        challengeService.getAllChallengesForUser(userId).stream()
                .filter(challenge -> challenge.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("User not authorized for this challenge or challenge not found"));

        List<ChallengeProgressResponse> progress = challengeService.getChallengeProgress(id);
        return ResponseEntity.ok(progress);
    }

    private ChallengeResponse convertToDto(Challenge challenge) {
        return new ChallengeResponse(
                challenge.getId(),
                challenge.getChallenger().getId(),
                challenge.getChallenger().getName(),
                challenge.getChallenged().getId(),
                challenge.getChallenged().getName(),
                challenge.getDescription(),
                challenge.getStartDate(),
                challenge.getEndDate(),
                challenge.getStatus()
        );
    }
}
