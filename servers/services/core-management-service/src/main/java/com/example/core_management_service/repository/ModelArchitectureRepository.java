package com.example.core_management_service.repository;

import com.example.core_management_service.entity.ModelArchitecture;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModelArchitectureRepository extends JpaRepository<ModelArchitecture, Long> {
    List<ModelArchitecture> findByTaskTypeIgnoreCaseOrderByNameAsc(String taskType);
}
