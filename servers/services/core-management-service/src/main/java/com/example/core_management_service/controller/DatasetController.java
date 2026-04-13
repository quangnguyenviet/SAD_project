package com.example.core_management_service.controller;

import com.example.core_management_service.dto.response.DatasetVersionItemResponse;
import com.example.core_management_service.service.DatasetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/datasets")
@RequiredArgsConstructor
public class DatasetController {
    private final DatasetService datasetService;


    @GetMapping("/roi/dataset-versions")
    public ResponseEntity<?> getRoiDatasetVersions() {
        try {
            List<DatasetVersionItemResponse> response = datasetService.getRoiDatasetVersions();
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }
}
