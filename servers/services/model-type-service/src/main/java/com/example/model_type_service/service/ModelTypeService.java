package com.example.model_type_service.service;

import com.example.model_type_service.entity.ModelType;
import com.example.model_type_service.repository.ModelTypeRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModelTypeService {

    private final ModelTypeRepository modelTypeRepository;

    public List<ModelType> getAllModelTypes() {
        return modelTypeRepository.findAllByOrderByNameAsc();
    }
}
