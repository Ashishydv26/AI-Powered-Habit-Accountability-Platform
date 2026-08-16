package com.example.habitai.repository;

import com.example.habitai.entity.Challenge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChallengeRepository extends JpaRepository<Challenge, Long> {
    List<Challenge> findByChallengedIdAndStatus(Long challengedId, Challenge.ChallengeStatus status);
    List<Challenge> findByChallengerIdOrChallengedId(Long challengerId, Long challengedId);
}
