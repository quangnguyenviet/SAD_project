package com.example.ai_spring_service.client;

import com.example.ai_spring_service.dto.CoreCreateDatasetVersionRequest;
import com.example.ai_spring_service.dto.CoreDatasetVersionDetailResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "core-management-service")
public interface CoreDatasetClient {

    @GetMapping("/api/datasets/roi/dataset-versions/{id}")
    CoreDatasetVersionDetailResponse getDatasetVersionById(@PathVariable("id") Long id);

    @PostMapping("/api/datasets/roi/dataset-versions")
    CoreDatasetVersionDetailResponse createDatasetVersion(@RequestBody CoreCreateDatasetVersionRequest request);
}
