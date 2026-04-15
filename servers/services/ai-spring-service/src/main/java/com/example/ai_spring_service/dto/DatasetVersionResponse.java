package com.example.ai_spring_service.dto;

import java.time.LocalDateTime;

public record DatasetVersionResponse(
        Long id,
        Long datasetId,
        String datasetName,
        String name,
        Double trainRatio,
        Double validationRatio,
        Double testRatio,
        String storageUrl,
        LocalDateTime createdAt
) {
}
