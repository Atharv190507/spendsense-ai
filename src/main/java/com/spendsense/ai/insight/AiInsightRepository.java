package com.spendsense.ai.insight;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiInsightRepository extends JpaRepository<AiInsight, Long> {
    Optional<AiInsight> findByUserIdAndPeriod(Long userId, String period);
}
