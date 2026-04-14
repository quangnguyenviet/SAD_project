package com.example.ai_spring_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StartRoiTrainingClientRequest {
    private Boolean useExistingVersion;
    private Long modelTypeId;
    private Long datasetVersionId;
    private String datasetVersionName;
    private Double trainRatio;
    private Double validationRatio;
    private Double testRatio;
    private Integer imageSize;
    private String modelArchitecture;
    private Integer epochs;
    private Integer batchSize;
}
