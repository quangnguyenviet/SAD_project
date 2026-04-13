package com.example.core_management_service.repository;

import com.example.core_management_service.entity.AiModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiModelRepository extends JpaRepository<AiModel, Long> {
}
