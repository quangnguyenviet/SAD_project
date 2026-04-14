package com.example.ai_spring_service.controller;

import com.example.ai_spring_service.dto.ModelResultItemResponse;
import com.example.ai_spring_service.service.RoiTrainingResultService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/train/roi")
@RequiredArgsConstructor
public class TrainingResultController {

    private final RoiTrainingResultService roiTrainingResultService;

    @GetMapping("/models/{modelId}/results")
    public ResponseEntity<?> getModelResults(@PathVariable Long modelId,
                                             @RequestParam(value = "limit", defaultValue = "24") int limit) {
        try {
            List<ModelResultItemResponse> response = roiTrainingResultService.getModelResults(modelId, limit);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    @GetMapping("/models/{modelId}/files")
    public ResponseEntity<Resource> getModelResultFile(
            @PathVariable Long modelId,
            @RequestParam String relativePath
    ) {
        try {
            FileSystemResource resource = roiTrainingResultService.loadModelResultFile(modelId, relativePath);
            String contentType = roiTrainingResultService.detectContentType(resource);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(resource);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}
