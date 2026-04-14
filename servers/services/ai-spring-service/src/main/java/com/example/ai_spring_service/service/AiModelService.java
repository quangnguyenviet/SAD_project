package com.example.ai_spring_service.service;

import com.example.ai_spring_service.dto.CoreDatasetVersionDetailResponse;
import com.example.ai_spring_service.entity.AiModel;
import com.example.ai_spring_service.entity.ModelType;
import com.example.ai_spring_service.enums.TrainingJobStatus;
import com.example.ai_spring_service.repository.AiModelRepository;
import com.example.ai_spring_service.repository.ModelTypeRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiModelService {

    private final AiModelRepository aiModelRepository;
    private final ModelTypeRepository modelTypeRepository;

    @Transactional
    public AiModel createQueuedModel(
            CoreDatasetVersionDetailResponse datasetVersion,
            String modelArchitecture,
            Integer epochs,
            Integer batchSize,
            Integer imageSize,
            Boolean useExistingVersion
    ) {
        ModelType modelType = modelTypeRepository.findByNameIgnoreCase("DETECT_FIELD")
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy model type: DETECT_FIELD"));

        AiModel model = new AiModel();
        model.setName("model_" + System.currentTimeMillis());
        model.setDatasetVersionId(datasetVersion.id());
        model.setModelTypeId(modelType.getId());
        model.setArchitecture(modelArchitecture);
        model.setStatus(TrainingJobStatus.QUEUED);

        Map<String, Object> hyperparameters = new LinkedHashMap<>();
        hyperparameters.put("epochs", epochs);
        hyperparameters.put("batchSize", batchSize);
        hyperparameters.put("modelArchitecture", modelArchitecture);
        hyperparameters.put("datasetVersionId", datasetVersion.id());
        hyperparameters.put("datasetVersionName", datasetVersion.name());
        hyperparameters.put("imageSize", imageSize);
        hyperparameters.put("datasetStorageUrl", datasetVersion.storageUrl());
        hyperparameters.put("useExistingVersion", useExistingVersion);
        model.setHyperparameters(hyperparameters);

        model.setIsActive(false);
        return aiModelRepository.save(model);
    }

    @Transactional
    public void markTrainingStarted(Long modelId) {
        aiModelRepository.findById(modelId).ifPresent(model -> {
            model.setStatus(TrainingJobStatus.TRAINING);
            if (model.getStartedAt() == null) {
                model.setStartedAt(LocalDateTime.now());
            }
            aiModelRepository.save(model);
        });
    }

    @Transactional
    public void finalizeTraining(
            Long modelId,
            String status,
            Map<String, Object> metrics,
            String weightsPath,
            String errorMessage,
            String logs
    ) {
        aiModelRepository.findById(modelId).ifPresent(model -> {
            TrainingJobStatus mappedStatus;
            try {
                mappedStatus = TrainingJobStatus.valueOf(status.toUpperCase());
            } catch (Exception ex) {
                mappedStatus = TrainingJobStatus.FAILED;
            }

            model.setStatus(mappedStatus);
            if (metrics != null && !metrics.isEmpty()) {
                model.setMetrics(metrics);
            }
            if (weightsPath != null && !weightsPath.isBlank()) {
                model.setWeightsPath(weightsPath);
            }
            if (errorMessage != null && !errorMessage.isBlank()) {
                model.setErrorMessage(errorMessage);
            }
            if (logs != null && !logs.isBlank()) {
                model.setLogs(logs);
            }

            model.setFinishedAt(LocalDateTime.now());
            aiModelRepository.save(model);
        });
    }
}
