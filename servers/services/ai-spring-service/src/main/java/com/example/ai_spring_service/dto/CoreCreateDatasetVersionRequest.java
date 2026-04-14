package com.example.ai_spring_service.dto;

public record CoreCreateDatasetVersionRequest(
        String datasetVersionName,
        Double trainRatio,
        Double validationRatio,
        Double testRatio,
        Integer imageSize
) {
}
