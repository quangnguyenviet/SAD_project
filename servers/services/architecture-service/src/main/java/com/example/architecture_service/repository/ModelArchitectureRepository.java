package com.example.architecture_service.repository;

import com.example.architecture_service.entity.ModelArchitecture;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModelArchitectureRepository extends JpaRepository<ModelArchitecture, Long> {
    List<ModelArchitecture> findAllByOrderByNameAsc();
    List<ModelArchitecture> findByTaskTypeIgnoreCaseOrderByNameAsc(String taskType);
}
