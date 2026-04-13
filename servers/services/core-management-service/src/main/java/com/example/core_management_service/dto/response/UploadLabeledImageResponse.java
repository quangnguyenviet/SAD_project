package com.example.core_management_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UploadLabeledImageResponse {
    private Long imageId;
    private Long datasetId;
    private String datasetName;
    private int annotationCount;
    private String storagePath;
}
