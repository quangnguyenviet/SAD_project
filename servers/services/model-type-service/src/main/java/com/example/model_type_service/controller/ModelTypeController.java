package com.example.model_type_service.controller;

import com.example.model_type_service.entity.ModelType;
import com.example.model_type_service.service.ModelTypeService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/models")
@RequiredArgsConstructor
public class ModelTypeController {

    private final ModelTypeService modelTypeService;

    @GetMapping("/types")
    public ResponseEntity<List<ModelType>> getModelTypes() {
        return ResponseEntity.ok(modelTypeService.getAllModelTypes());
    }
}
