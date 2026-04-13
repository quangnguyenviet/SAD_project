package com.example.core_management_service.dto.response;

import com.example.core_management_service.entity.enums.TrainingJobStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class StartRoiTrainingResponse {
    private Long jobId;
    private Long datasetVersionId;
    private TrainingJobStatus status;
}
