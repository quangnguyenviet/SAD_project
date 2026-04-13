package com.example.core_management_service.repository;

import com.example.core_management_service.entity.Image;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImageRepository extends JpaRepository<Image, Long> {
	List<Image> findByDatasetId(Long datasetId);
}
