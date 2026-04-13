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

    @NotBlank
    private String datasetName;

    @NotBlank
    private String datasetVersionName;

    @NotNull
    @Min(0)
    @Max(1)
    private Double trainRatio;

    @NotNull
    @Min(0)
    @Max(1)
    private Double validationRatio;

    @NotNull
    @Min(0)
    @Max(1)
    private Double testRatio;

    @NotNull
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
