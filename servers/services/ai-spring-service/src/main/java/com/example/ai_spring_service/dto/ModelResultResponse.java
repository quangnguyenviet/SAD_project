package com.example.ai_spring_service.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ModelResultResponse {
    private Long modelId;
    private Long datasetVersionId;
    private String datasetVersionName;
    private String storageUrl;
    private List<ModelResultItemResponse> images;
}
