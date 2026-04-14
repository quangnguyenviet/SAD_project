package com.example.core_management_service.controller;

import com.example.core_management_service.dto.response.ModelArchitectureItemResponse;
import com.example.core_management_service.service.ModelArchitectureService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/model-architectures")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ModelArchitectureController {

    private final ModelArchitectureService modelArchitectureService;

    @GetMapping
    public List<ModelArchitectureItemResponse> getModelArchitectures(
            @RequestParam(value = "taskType", required = false) String taskType
    ) {
        return modelArchitectureService.getModelArchitectures(taskType);
    }
}
