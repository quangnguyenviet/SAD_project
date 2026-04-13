package com.example.core_management_service.repository;

import com.example.core_management_service.entity.Annotation;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnotationRepository extends JpaRepository<Annotation, Long> {
	List<Annotation> findByImageIdIn(Collection<Long> imageIds);
}
