package com.example.core_management_service.controller;

import com.example.core_management_service.dto.request.StartRoiTrainingRequest;
import com.example.core_management_service.dto.request.TrainingCallbackRequest;
import com.example.core_management_service.dto.response.DatasetVersionItemResponse;
import com.example.core_management_service.dto.response.StartRoiTrainingResponse;
import com.example.core_management_service.dto.response.TrainingProgressResponse;
import com.example.core_management_service.service.RoiTrainingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/training/roi")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RoiTrainingController {

    private final RoiTrainingService roiTrainingService;

    @PostMapping("/start")
    public ResponseEntity<?> startTraining(@Valid @RequestBody StartRoiTrainingRequest request) {
        try {
            StartRoiTrainingResponse response = roiTrainingService.startTraining(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    @GetMapping("/jobs/{jobId}/progress")
    public ResponseEntity<?> getProgress(@PathVariable Long jobId) {
        try {
            TrainingProgressResponse response = roiTrainingService.getTrainingProgress(jobId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    @PostMapping("/jobs/{jobId}/callback")
    public ResponseEntity<?> trainingCallback(
            @PathVariable Long jobId,
            @RequestHeader(value = "X-Callback-Secret", required = false) String secret,
            @RequestBody TrainingCallbackRequest request
    ) {
        try {
            roiTrainingService.handleTrainingCallback(jobId, secret, request);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }
}
