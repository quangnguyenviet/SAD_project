package com.example.core_management_service.service;

import com.example.core_management_service.dto.response.DatasetVersionItemResponse;
import com.example.core_management_service.entity.Dataset;
import com.example.core_management_service.enums.DatasetNameEnum;
import com.example.core_management_service.repository.DatasetRepository;
import com.example.core_management_service.repository.DatasetVersionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DatasetService {
    private final DatasetRepository datasetRepository;
    private final DatasetVersionRepository datasetVersionRepository;

    public List<DatasetVersionItemResponse> getRoiDatasetVersions() {
        Dataset dataset = datasetRepository.findByName(DatasetNameEnum.ROI_DATASET.name())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset: " + DatasetNameEnum.ROI_DATASET.name()));

        return datasetVersionRepository.findByDatasetIdOrderByCreatedAtDesc(dataset.getId())
                .stream()
                .map(v -> new DatasetVersionItemResponse(
                        v.getId(),
                        dataset.getId(),
                        dataset.getName(),
                        v.getName(),
                        v.getTrainRatio(),
                        v.getValidationRatio(),
                        v.getTestRatio(),
                        v.getImageSize(),
                        v.getCreatedAt()
                ))
                .toList();
    }
}
