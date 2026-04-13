package com.example.core_management_service.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StartRoiTrainingRequest {

    private Boolean useExistingVersion;

    private Long datasetVersionId;

    private String datasetVersionName;

    @Min(0)
    @Max(1)
    private Double trainRatio;

    @Min(0)
    @Max(1)
    private Double validationRatio;

    @Min(0)
    @Max(1)
    private Double testRatio;

    @Min(64)
    private Integer imageSize;

    @NotBlank
    private String modelArchitecture;

    @NotNull
    @Min(1)
    private Integer epochs;

    @NotNull
    @Min(1)
    private Integer batchSize;
}
