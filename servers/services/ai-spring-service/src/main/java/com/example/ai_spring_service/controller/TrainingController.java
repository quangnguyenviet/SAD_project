package com.example.ai_spring_service.controller;

import com.example.ai_spring_service.client.CoreDatasetClient;
import com.example.ai_spring_service.dto.CoreCreateDatasetVersionRequest;
import com.example.ai_spring_service.dto.CoreDatasetVersionDetailResponse;
import com.example.ai_spring_service.dto.StartRoiTrainingClientRequest;
import com.example.ai_spring_service.dto.StartRoiTrainingResponse;
import com.example.ai_spring_service.dto.TrainRoiRequest;
import com.example.ai_spring_service.dto.TrainingProgressResponse;
import com.example.ai_spring_service.entity.AiModel;
import com.example.ai_spring_service.enums.TrainingJobStatus;
import com.example.ai_spring_service.service.AiModelService;
import com.example.ai_spring_service.service.TrainingOrchestratorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/train/roi")
@RequiredArgsConstructor
public class TrainingController {

    private final TrainingOrchestratorService trainingOrchestratorService;
    private final CoreDatasetClient coreDatasetClient;
    private final AiModelService aiModelService;

//    @PostMapping
//    public ResponseEntity<?> startTrainingInternal(@RequestBody TrainRoiRequest request) {
//        try {
//            trainingOrchestratorService.startTraining(request);
//            return ResponseEntity.ok(Map.of(
//                    "jobId", request.jobId(),
//                    "status", "QUEUED"
//            ));
//        } catch (IllegalArgumentException ex) {
//            return ResponseEntity.badRequest().body(ex.getMessage());
//        }
//    }

    @PostMapping("/start")
    public ResponseEntity<?> startTraining(@RequestBody StartRoiTrainingClientRequest request) {
        try {
            CoreDatasetVersionDetailResponse datasetVersion;
            if (Boolean.TRUE.equals(request.getUseExistingVersion())) {
                if (request.getDatasetVersionId() == null) {
                    throw new IllegalArgumentException("Vui lòng chọn dataset version có sẵn");
                }
                datasetVersion = coreDatasetClient.getDatasetVersionById(request.getDatasetVersionId());
            } else {
                // create new dataset version
                datasetVersion = coreDatasetClient.createDatasetVersion(new CoreCreateDatasetVersionRequest(
                        request.getDatasetVersionName(),
                        request.getTrainRatio(),
                        request.getValidationRatio(),
                        request.getTestRatio(),
                        request.getImageSize()
                ));
            }

            Integer trainingImageSize = request.getImageSize() != null
                    ? request.getImageSize()
                    : (datasetVersion.imageSize() == null ? 640 : datasetVersion.imageSize());

            AiModel model = aiModelService.createQueuedModel(
                    datasetVersion,
                    request.getModelTypeId(),
                    request.getModelArchitecture(),
                    request.getEpochs(),
                    request.getBatchSize(),
                    trainingImageSize,
                    request.getUseExistingVersion()
            );

            TrainRoiRequest trainRequest = new TrainRoiRequest(
                    model.getId(),
                    datasetVersion.storageUrl(),
                    datasetVersion.storageUrl() + "/data.yaml",
                    request.getModelArchitecture(),
                    request.getEpochs(),
                    request.getBatchSize(),
                    trainingImageSize
            );

            trainingOrchestratorService.startTraining(trainRequest);

            return ResponseEntity.ok(new StartRoiTrainingResponse(
                    model.getId(),
                    datasetVersion.id(),
                    TrainingJobStatus.TRAINING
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
