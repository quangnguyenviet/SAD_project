package com.example.model_type_service.repository;

import com.example.model_type_service.entity.ModelType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModelTypeRepository extends JpaRepository<ModelType, Long> {
    List<ModelType> findAllByOrderByNameAsc();
}
