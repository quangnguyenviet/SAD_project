package com.example.core_management_service.service;

import com.example.core_management_service.dto.response.ModelTypeItemResponse;
import com.example.core_management_service.repository.ModelTypeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModelService {

    private final ModelTypeRepository modelTypeRepository;

    public List<ModelTypeItemResponse> getModelTypes() {
        return modelTypeRepository.findAll()
                .stream()
                .map(type -> new ModelTypeItemResponse(type.getId(), type.getName()))
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .toList();
    }
}
