package com.example.ai_spring_service.client;

import com.example.ai_spring_service.dto.CoreCreateDatasetVersionRequest;
import com.example.ai_spring_service.dto.DatasetVersionResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "core-management-service")
public interface DataClient {

    @GetMapping("/api/datasets/roi/dataset-versions/{id}")
    DatasetVersionResponse getDatasetVersionById(@PathVariable("id") Long id);

    @PostMapping("/api/datasets/roi/dataset-versions")
    DatasetVersionResponse createDatasetVersion(@RequestBody CoreCreateDatasetVersionRequest request);
}
