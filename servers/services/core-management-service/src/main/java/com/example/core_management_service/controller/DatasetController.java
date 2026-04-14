package com.example.core_management_service.controller;

import com.example.core_management_service.dto.request.CreateRoiDatasetVersionRequest;
import com.example.core_management_service.dto.response.DatasetVersionDetailResponse;
import com.example.core_management_service.dto.response.DatasetVersionItemResponse;
import com.example.core_management_service.entity.DatasetVersion;
import com.example.core_management_service.service.DatasetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @GetMapping("/roi/dataset-versions/{id}")
    public ResponseEntity<?> getRoiDatasetVersionById(@PathVariable Long id) {
        try {
            DatasetVersionDetailResponse response = datasetService.getRoiDatasetVersionDetail(id);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    @PostMapping("/roi/dataset-versions")
    public ResponseEntity<?> createRoiDatasetVersion(@Valid @RequestBody CreateRoiDatasetVersionRequest request) {
        try {
            DatasetVersion created = datasetService.createRoiDatasetVersion(request);
            DatasetVersionDetailResponse response = datasetService.getRoiDatasetVersionDetail(created.getId());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }
}
