package com.example.core_management_service.service;

import com.example.core_management_service.dto.response.ModelArchitectureItemResponse;
import com.example.core_management_service.entity.ModelArchitecture;
import com.example.core_management_service.repository.ModelArchitectureRepository;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModelArchitectureService {

    private final ModelArchitectureRepository modelArchitectureRepository;

    public List<ModelArchitectureItemResponse> getModelArchitectures(String taskType) {
        List<ModelArchitecture> architectures;
        if (taskType == null || taskType.isBlank()) {
            architectures = modelArchitectureRepository.findAll();
        } else {
            architectures = modelArchitectureRepository.findByTaskTypeIgnoreCaseOrderByNameAsc(taskType.trim());
        }

        return architectures.stream()
                .sorted(Comparator.comparing(ModelArchitecture::getName, String.CASE_INSENSITIVE_ORDER))
                .map(a -> new ModelArchitectureItemResponse(a.getId(), a.getName(), a.getTaskType()))
                .toList();
    }
}
