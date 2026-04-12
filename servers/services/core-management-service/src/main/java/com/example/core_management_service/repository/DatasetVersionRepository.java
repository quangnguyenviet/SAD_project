package com.example.core_management_service.repository;

import com.example.core_management_service.entity.DatasetVersion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DatasetVersionRepository extends JpaRepository<DatasetVersion, Long> {
}
