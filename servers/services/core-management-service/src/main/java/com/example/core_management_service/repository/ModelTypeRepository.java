package com.example.core_management_service.repository;

import com.example.core_management_service.entity.ModelType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModelTypeRepository extends JpaRepository<ModelType, Long> {
    Optional<ModelType> findByNameIgnoreCase(String name);
}
