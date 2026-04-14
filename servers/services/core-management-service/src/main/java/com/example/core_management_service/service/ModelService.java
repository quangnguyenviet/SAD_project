package com.example.core_management_service.service;

import com.example.core_management_service.dto.response.ModelTypeItemResponse;
import com.example.core_management_service.entity.ModelType;
import com.example.core_management_service.repository.ModelTypeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModelService {

    private final ModelTypeRepository modelTypeRepository;

    public List<ModelType> getModelTypes() {
        return modelTypeRepository.findAll()
                .stream()
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .toList();
    }
}
