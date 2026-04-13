package com.example.core_management_service.repository;

import com.example.core_management_service.entity.DatasetVersion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatasetVersionRepository extends JpaRepository<DatasetVersion, Long> {
	List<DatasetVersion> findByDatasetIdOrderByCreatedAtDesc(Long datasetId);
	boolean existsByName(String name);
}
