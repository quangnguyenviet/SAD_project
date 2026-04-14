package com.example.architecture_service.controller;

import com.example.architecture_service.entity.ModelArchitecture;
import com.example.architecture_service.service.ModelArchitectureService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/model-architectures")
@RequiredArgsConstructor
public class ModelArchitectureController {

    private final ModelArchitectureService modelArchitectureService;

    @GetMapping
    public ResponseEntity<List<ModelArchitecture>> getModelArchitectures(
            @RequestParam(value = "taskType", required = false) String taskType
    ) {
        return ResponseEntity.ok(modelArchitectureService.getModelArchitectures(taskType));
    }
}
