package com.example.core_management_service.repository;

import com.example.core_management_service.entity.AiModel;
import com.example.core_management_service.entity.enums.ModelTaskType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiModelRepository extends JpaRepository<AiModel, Long> {
	Optional<AiModel> findByNameAndTaskType(String name, ModelTaskType taskType);
}
