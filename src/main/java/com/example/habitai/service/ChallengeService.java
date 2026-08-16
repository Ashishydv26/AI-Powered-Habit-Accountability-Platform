package com.example.habitai.service;

import com.example.habitai.entity.Challenge;
import com.example.habitai.entity.User;
import com.example.habitai.repository.ChallengeOutcomeRepository;
import com.example.habitai.repository.ChallengeRepository;
import com.example.habitai.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.habitai.dto.ChallengeProgressResponse;
import com.example.habitai.entity.ChallengeOutcome;
import com.example.habitai.entity.Habit;

@Service
public class ChallengeService {

    private final ChallengeRepository challengeRepository;
    private final UserRepository userRepository;
    private final HabitService habitService;
    private final ExperienceService experienceService;
    private final ChallengeOutcomeRepository challengeOutcomeRepository;

    private static final Logger logger = LoggerFactory.getLogger(ChallengeService.class);

    public ChallengeService(ChallengeRepository challengeRepository, UserRepository userRepository, HabitService habitService, ExperienceService experienceService, ChallengeOutcomeRepository challengeOutcomeRepository) {
        this.challengeRepository = challengeRepository;
        this.userRepository = userRepository;
        this.habitService = habitService;
        this.experienceService = experienceService;
        this.challengeOutcomeRepository = challengeOutcomeRepository;
    }

    public Challenge createChallenge(Long challengerId, Long challengedUserId, String description, Instant startDate, Instant endDate) {
        User challenger = userRepository.findById(challengerId)
                .orElseThrow(() -> new RuntimeException("Challenger not found"));
        User challenged = userRepository.findById(challengedUserId)
                .orElseThrow(() -> new RuntimeException("Challenged user not found"));

        Challenge challenge = Challenge.builder()
                .challenger(challenger)
                .challenged(challenged)
                .description(description)
                .startDate(startDate)
                .endDate(endDate)
                .status(Challenge.ChallengeStatus.PENDING)
                .build();
        return challengeRepository.save(challenge);
    }

    public Optional<Challenge> acceptChallenge(Long challengeId, Long challengedUserId) {
        logger.info("Attempting to accept challenge. Challenge ID: {}, Challenged User ID: {}", challengeId, challengedUserId);
        return challengeRepository.findById(challengeId).map(challenge -> {
            logger.info("Challenge found: ID={}, Status={}, ChallengedBy={}", challenge.getId(), challenge.getStatus(), challenge.getChallenged().getId());
            if (!challenge.getChallenged().getId().equals(challengedUserId) || challenge.getStatus() != Challenge.ChallengeStatus.PENDING) {
                logger.warn("Cannot accept challenge: User ID mismatch (expected {} but got {}), or status is not PENDING (current status: {}).", challenge.getChallenged().getId(), challengedUserId, challenge.getStatus());
                return null; // Not authorized or cannot accept a non-pending challenge
            }
            challenge.setStatus(Challenge.ChallengeStatus.ACCEPTED);
            logger.info("Challenge {} status set to ACCEPTED.", challenge.getId());
            return challengeRepository.save(challenge);
        });
    }

    public Optional<Challenge> declineChallenge(Long challengeId, Long challengedUserId) {
        return challengeRepository.findById(challengeId).map(challenge -> {
            if (!challenge.getChallenged().getId().equals(challengedUserId) || challenge.getStatus() != Challenge.ChallengeStatus.PENDING) {
                return null; // Not authorized or cannot decline a non-pending challenge
            }
            challenge.setStatus(Challenge.ChallengeStatus.DECLINED);
            return challengeRepository.save(challenge);
        });
    }

    public List<Challenge> getPendingChallengesForUser(Long userId) {
        return challengeRepository.findByChallengedIdAndStatus(userId, Challenge.ChallengeStatus.PENDING);
    }

    public List<Challenge> getAllChallengesForUser(Long userId) {
        return challengeRepository.findByChallengerIdOrChallengedId(userId, userId);
    }

    public List<ChallengeProgressResponse> getChallengeProgress(Long challengeId) {
        Optional<Challenge> optionalChallenge = challengeRepository.findById(challengeId);
        if (optionalChallenge.isEmpty()) {
            throw new RuntimeException("Challenge not found");
        }
        Challenge challenge = optionalChallenge.get();

        User challenger = challenge.getChallenger();
        User challenged = challenge.getChallenged();

        return List.of(
                getParticipantProgress(challenge, challenger),
                getParticipantProgress(challenge, challenged)
        );
    }

    private ChallengeProgressResponse getParticipantProgress(Challenge challenge, User user) {
        int totalCheckIns = habitService.getAllHabits(user.getId()).stream()
                .flatMap(habit -> habitService.getCheckInsForHabit(habit.getId(), user.getId()).stream())
                .filter(checkIn -> checkIn.getCreatedAt().isAfter(challenge.getStartDate()) && checkIn.getCreatedAt().isBefore(challenge.getEndDate()))
                .collect(Collectors.toList()).size();

        int currentStreak = habitService.getAllHabits(user.getId()).stream()
                .mapToInt(Habit::getStreak)
                .max().orElse(0); // Get the maximum streak among user's habits

        return new ChallengeProgressResponse(
                challenge.getId(),
                user.getId(),
                user.getName(),
                currentStreak,
                totalCheckIns
        );
    }

    @Transactional
    public Optional<Challenge> completeChallenge(Long challengeId) {
        return challengeRepository.findById(challengeId).map(challenge -> {
            if (challenge.getStatus() != Challenge.ChallengeStatus.ACCEPTED) {
                return null; // Only accepted challenges can be completed
            }

            // Implement logic for determining winner/loser and applying penalties/rewards
            // For simplicity, let's say the one with higher totalCheckIns wins.
            List<ChallengeProgressResponse> progress = getChallengeProgress(challengeId);
            if (progress.size() != 2) {
                throw new RuntimeException("Invalid challenge state for completion: unexpected number of participants.");
            }

            ChallengeProgressResponse challengerProgress = progress.get(0);
            ChallengeProgressResponse challengedProgress = progress.get(1);

            User winner = null;
            User loser = null;
            int pointsToAward = 0;
            int pointsToLose = 0;
            String outcomeDescription = "";

            if (challengerProgress.getTotalCheckIns() > challengedProgress.getTotalCheckIns()) {
                winner = userRepository.findById(challengerProgress.getUserId()).orElseThrow();
                loser = userRepository.findById(challengedProgress.getUserId()).orElseThrow();
                pointsToAward = 50; // Example reward
                pointsToLose = 20; // Example penalty
                outcomeDescription = winner.getName() + " won the challenge against " + loser.getName() + ".";
            } else if (challengedProgress.getTotalCheckIns() > challengerProgress.getTotalCheckIns()) {
                winner = userRepository.findById(challengedProgress.getUserId()).orElseThrow();
                loser = userRepository.findById(challengerProgress.getUserId()).orElseThrow();
                pointsToAward = 50; // Example reward
                pointsToLose = 20; // Example penalty
                outcomeDescription = winner.getName() + " won the challenge against " + loser.getName() + ".";
            } else {
                // Draw
                outcomeDescription = "The challenge between " + challenge.getChallenger().getName() + " and " + challenge.getChallenged().getName() + " ended in a draw.";
            }

            if (winner != null) {
                experienceService.addXp(winner.getId(), pointsToAward);
                challengeOutcomeRepository.save(ChallengeOutcome.builder()
                        .challenge(challenge)
                        .user(winner)
                        .pointsAwarded(pointsToAward)
                        .pointsLost(0)
                        .outcomeDescription(outcomeDescription)
                        .build());
            }
            if (loser != null) {
                experienceService.addXp(loser.getId(), -pointsToLose); // Deduct XP
                challengeOutcomeRepository.save(ChallengeOutcome.builder()
                        .challenge(challenge)
                        .user(loser)
                        .pointsAwarded(0)
                        .pointsLost(pointsToLose)
                        .outcomeDescription(outcomeDescription)
                        .build());
            }

            challenge.setStatus(Challenge.ChallengeStatus.COMPLETED);
            return challengeRepository.save(challenge);
        });
    }
}
