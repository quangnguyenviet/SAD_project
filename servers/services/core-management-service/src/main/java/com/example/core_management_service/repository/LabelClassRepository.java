package com.example.core_management_service.repository;

import com.example.core_management_service.entity.LabelClass;
import com.example.core_management_service.entity.enums.LabelClassType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LabelClassRepository extends JpaRepository<LabelClass, Long> {
    List<LabelClass> findByType(LabelClassType type);

    Optional<LabelClass> findByNameIgnoreCase(String name);
}
