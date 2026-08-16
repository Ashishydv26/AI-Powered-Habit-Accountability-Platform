package com.example.habitai.repository;

import com.example.habitai.entity.Experience;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {
    Optional<Experience> findByUserId(Long userId);
}
