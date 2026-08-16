package com.example.habitai.repository;

import com.example.habitai.entity.CheckIn;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CheckInRepository extends JpaRepository<CheckIn, Long> {
    List<CheckIn> findByHabitIdAndUserId(Long habitId, Long userId);
    Optional<CheckIn> findByHabitIdAndUserIdAndCreatedAtBetween(Long habitId, Long userId, Instant startOfDay, Instant endOfDay);
}
