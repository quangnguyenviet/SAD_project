package com.example.core_management_service.dto.response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DatasetVersionDetailResponse {
    private Long id;
    private Long datasetId;
    private String datasetName;
    private String name;
    private Double trainRatio;
    private Double validationRatio;
    private Double testRatio;
    private Integer imageSize;
    private String storageUrl;
    private LocalDateTime createdAt;
}
