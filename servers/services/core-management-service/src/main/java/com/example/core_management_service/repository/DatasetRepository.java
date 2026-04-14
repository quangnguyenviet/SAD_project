package com.example.core_management_service.repository;

import com.example.core_management_service.entity.Dataset;
import com.example.core_management_service.entity.enums.DatasetType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatasetRepository extends JpaRepository<Dataset, Long> {
	Optional<Dataset> findByName(String name);
	List<Dataset> findByType(DatasetType type);

}
