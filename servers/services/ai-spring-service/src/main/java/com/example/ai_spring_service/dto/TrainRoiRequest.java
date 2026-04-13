package com.example.ai_spring_service.dto;

public record TrainRoiRequest(
        Long jobId,
        Long datasetVersionId,
        String datasetVersionName,
        String datasetStorageUrl,
        String dataYamlPath,
        String modelArchitecture,
        Integer epochs,
        Integer batchSize,
        Integer imageSize
) {
}
