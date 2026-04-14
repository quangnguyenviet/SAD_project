package com.example.ai_spring_service.dto;

import com.example.ai_spring_service.enums.TrainingJobStatus;

public record StartRoiTrainingResponse(
        Long jobId,
        Long datasetVersionId,
        TrainingJobStatus status
) {
}
