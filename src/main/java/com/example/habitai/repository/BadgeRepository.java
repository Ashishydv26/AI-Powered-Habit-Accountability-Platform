package com.example.habitai.repository;

import com.example.habitai.entity.Badge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BadgeRepository extends JpaRepository<Badge, Long> {
    Optional<Badge> findByCriteria(String criteria);
    Optional<Badge> findByName(String name);
}
