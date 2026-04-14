package com.example.core_management_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "ai-spring-service")
public interface AiSpringServiceClient {

    @PostMapping("/train/roi")
    Map<String, Object> startTraining(@RequestBody Map<String, Object> trainingRequest);

    @GetMapping("/train/roi/{jobId}/progress")
    Map<String, Object> getTrainingProgress(@PathVariable("jobId") Long jobId);
}
