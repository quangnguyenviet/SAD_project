package com.example.architecture_service.service;

import com.example.architecture_service.entity.ModelArchitecture;
import com.example.architecture_service.repository.ModelArchitectureRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModelArchitectureService {

    private final ModelArchitectureRepository modelArchitectureRepository;

    public List<ModelArchitecture> getModelArchitectures(String taskType) {
        if (taskType == null || taskType.isBlank()) {
            return modelArchitectureRepository.findAllByOrderByNameAsc();
        }
        return modelArchitectureRepository.findByTaskTypeIgnoreCaseOrderByNameAsc(taskType);
    }
}
