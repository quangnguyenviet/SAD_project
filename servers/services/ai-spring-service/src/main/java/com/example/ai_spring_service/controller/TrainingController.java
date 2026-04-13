package com.example.ai_spring_service.controller;

import com.example.ai_spring_service.dto.TrainRoiRequest;
import com.example.ai_spring_service.dto.TrainingProgressResponse;
import com.example.ai_spring_service.service.TrainingOrchestratorService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/train/roi")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TrainingController {

    private final TrainingOrchestratorService trainingOrchestratorService;

    @PostMapping
    public ResponseEntity<?> startTraining(@RequestBody TrainRoiRequest request) {
        try {
            trainingOrchestratorService.startTraining(request);
            return ResponseEntity.ok(Map.of(
                    "jobId", request.jobId(),
                    "status", "QUEUED"
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    @GetMapping("/{jobId}/progress")
    public ResponseEntity<?> getProgress(@PathVariable Long jobId) {
        try {
            TrainingProgressResponse response = trainingOrchestratorService.getProgress(jobId);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }
}
