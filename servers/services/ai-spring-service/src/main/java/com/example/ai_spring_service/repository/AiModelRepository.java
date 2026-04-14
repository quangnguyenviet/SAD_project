package com.example.ai_spring_service.repository;

import com.example.ai_spring_service.entity.AiModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiModelRepository extends JpaRepository<AiModel, Long> {
}
