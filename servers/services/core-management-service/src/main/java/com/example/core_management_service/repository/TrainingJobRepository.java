package com.example.core_management_service.repository;

import com.example.core_management_service.entity.TrainingJob;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingJobRepository extends JpaRepository<TrainingJob, Long> {
}
