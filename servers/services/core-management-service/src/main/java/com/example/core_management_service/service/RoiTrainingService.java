package com.example.core_management_service.service;

import com.example.core_management_service.client.AiSpringServiceClient;
import com.example.core_management_service.dto.request.StartRoiTrainingRequest;
import com.example.core_management_service.dto.request.TrainingCallbackRequest;
import com.example.core_management_service.dto.response.StartRoiTrainingResponse;
import com.example.core_management_service.dto.response.TrainingProgressResponse;
import com.example.core_management_service.entity.AiModel;
import com.example.core_management_service.entity.DatasetVersion;
import com.example.core_management_service.entity.ModelType;
import com.example.core_management_service.entity.enums.TrainingJobStatus;
import com.example.core_management_service.repository.AiModelRepository;
import com.example.core_management_service.repository.ModelTypeRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoiTrainingService {

    private final AiModelRepository aiModelRepository;
    private final ModelTypeRepository modelTypeRepository;
    private final AiSpringServiceClient aiSpringServiceClient;
    private final DatasetService datasetService;

    @Value("${app.ai-service.callback-secret:dev-callback-secret}")
    private String callbackSecret;

    public StartRoiTrainingResponse startTraining(StartRoiTrainingRequest request) {

        DatasetVersion savedVersion;
        if (Boolean.TRUE.equals(request.getUseExistingVersion())) {
            savedVersion = datasetService.findById(request.getDatasetVersionId());
        } else {
            savedVersion = datasetService.createRoiDatasetVersion(request);
        }

        Integer trainingImageSize = resolveTrainingImageSize(request, savedVersion);
        String modelName = "model_" + System.currentTimeMillis();

        ModelType modelType = modelTypeRepository.findByNameIgnoreCase("DETECT_FIELD")
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy model type: DETECT_FIELD"));

        AiModel model = new AiModel();
        model.setName(modelName);
        model.setModelType(modelType);
        model.setArchitecture(request.getModelArchitecture());
        model.setDatasetVersion(savedVersion);
        model.setStatus(TrainingJobStatus.QUEUED);

        Map<String, Object> hyperparameters = new LinkedHashMap<>();
        hyperparameters.put("epochs", request.getEpochs());
        hyperparameters.put("batchSize", request.getBatchSize());
        hyperparameters.put("modelArchitecture", request.getModelArchitecture());
        hyperparameters.put("datasetVersionId", savedVersion.getId());
        hyperparameters.put("datasetVersionName", savedVersion.getName());
        hyperparameters.put("imageSize", trainingImageSize);
        hyperparameters.put("datasetStorageUrl", savedVersion.getStorageUrl());
        hyperparameters.put("useExistingVersion", request.getUseExistingVersion());

        model.setHyperparameters(hyperparameters);
        model.setIsActive(false);

        AiModel savedModel = aiModelRepository.save(model);

        notifyAiSpringService(savedModel.getId(), request, savedVersion);
        updateModelStatus(savedModel.getId(), TrainingJobStatus.TRAINING);

        return new StartRoiTrainingResponse(
                savedModel.getId(),
                savedVersion.getId(),
                TrainingJobStatus.TRAINING
        );
    }

    public TrainingProgressResponse getTrainingProgress(Long jobId) {
        AiSpringProgressResponse aiProgress = fetchAiSpringProgress(jobId);
        if (aiProgress != null) {
            Integer totalEpoch = extractTotalEpochFromModel(jobId);
            return new TrainingProgressResponse(
                    jobId,
                    mapTrainingStatus(aiProgress.status()),
                    aiProgress.currentEpoch() == null ? 0 : aiProgress.currentEpoch(),
                    totalEpoch,
                    aiProgress.progressPercent() == null ? 0 : aiProgress.progressPercent(),
                    aiProgress.logs() == null ? List.of() : aiProgress.logs()
            );
        }

        AiModel model = aiModelRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy model/training record: " + jobId));
        return new TrainingProgressResponse(
                jobId,
                model.getStatus(),
                0,
                extractTotalEpoch(model),
                0,
                model.getLogs() == null || model.getLogs().isBlank()
                        ? List.of("Không có tiến trình realtime.")
                        : List.of(model.getLogs().split(System.lineSeparator()))
        );
    }

    private void notifyAiSpringService(Long jobId, StartRoiTrainingRequest request, DatasetVersion version) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("jobId", jobId);
            payload.put("datasetStorageUrl", version.getStorageUrl());
            payload.put("dataYamlPath", version.getStorageUrl() + "/data.yaml");
            payload.put("modelArchitecture", request.getModelArchitecture());
            payload.put("epochs", request.getEpochs());
            payload.put("batchSize", request.getBatchSize());
            payload.put("imageSize", resolveTrainingImageSize(request, version));

            aiSpringServiceClient.startTraining(payload);

            aiModelRepository.findById(jobId).ifPresent(model -> {
                model.setLogs(appendLog(model.getLogs(), "Đã gửi request huấn luyện sang ai-spring-service (Feign)"));
                aiModelRepository.save(model);
            });
        } catch (Exception ex) {
            throw new RuntimeException("Không gọi được ai-spring-service qua Feign: " + ex.getMessage(), ex);
        }
    }

    @Transactional
    public void handleTrainingCallback(Long jobId, String secret, TrainingCallbackRequest callback) {
        if (callbackSecret != null && !callbackSecret.isBlank() && !Objects.equals(callbackSecret, secret)) {
            throw new IllegalArgumentException("Callback secret không hợp lệ");
        }

        AiModel model = aiModelRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy model/training record: " + jobId));

        TrainingJobStatus status = mapTrainingStatus(callback.status());
        model.setStatus(status);
        if (callback.metrics() != null && !callback.metrics().isEmpty()) {
            model.setMetrics(callback.metrics());
        }
        if (callback.weightsPath() != null && !callback.weightsPath().isBlank()) {
            model.setWeightsPath(callback.weightsPath());
        }

        if (callback.logs() != null && !callback.logs().isEmpty()) {
            model.setLogs(String.join(System.lineSeparator(), callback.logs()));
        }
        if (callback.errorMessage() != null && !callback.errorMessage().isBlank()) {
            model.setErrorMessage(callback.errorMessage());
        }

        if (status == TrainingJobStatus.TRAINING && model.getStartedAt() == null) {
            model.setStartedAt(LocalDateTime.now());
        }
        if (status == TrainingJobStatus.COMPLETED || status == TrainingJobStatus.FAILED) {
            model.setFinishedAt(LocalDateTime.now());
        }

        aiModelRepository.save(model);
    }

    private AiSpringProgressResponse fetchAiSpringProgress(Long jobId) {
        try {
            Map<String, Object> response = aiSpringServiceClient.getTrainingProgress(jobId);
            String status = String.valueOf(response.getOrDefault("status", "QUEUED"));
            Integer currentEpoch = toInt(response.get("currentEpoch"));
            Integer progressPercent = toInt(response.get("progressPercent"));
            List<String> logs = (List<String>) response.getOrDefault("logs", List.of());
            Map<String, Object> metrics = (Map<String, Object>) response.getOrDefault("metrics", Map.of());
            String weightsPath = response.get("weightsPath") == null ? null : String.valueOf(response.get("weightsPath"));

            return new AiSpringProgressResponse(
                    status,
                    currentEpoch == null ? 0 : currentEpoch,
                    progressPercent == null ? 0 : progressPercent,
                    logs,
                    metrics,
                    weightsPath
            );
        } catch (Exception ex) {
            return null;
        }
    }

//
    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }
//
    private Integer resolveTrainingImageSize(StartRoiTrainingRequest request, DatasetVersion version) {
        if (request.getImageSize() != null) {
            return request.getImageSize();
        }
        if (version.getImageSize() != null) {
            return version.getImageSize();
        }
        return 640;
    }
//
    private TrainingJobStatus mapTrainingStatus(String status) {
        try {
            return TrainingJobStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return TrainingJobStatus.TRAINING;
        }
    }

    @Transactional
    protected void updateModelStatus(Long modelId, TrainingJobStatus status) {
        aiModelRepository.findById(modelId).ifPresent(model -> {
            model.setStatus(status);
            if (status == TrainingJobStatus.TRAINING && model.getStartedAt() == null) {
                model.setStartedAt(LocalDateTime.now());
            }
            if (status == TrainingJobStatus.FAILED || status == TrainingJobStatus.COMPLETED) {
                model.setFinishedAt(LocalDateTime.now());
            }
            aiModelRepository.save(model);
        });
    }

    @Transactional
    protected void updateModelCompleted(Long modelId, Map<String, Object> metrics, String weightsPath) {
        aiModelRepository.findById(modelId).ifPresent(model -> {
            model.setStatus(TrainingJobStatus.COMPLETED);
            model.setMetrics(metrics);
            model.setWeightsPath(weightsPath);
            model.setFinishedAt(LocalDateTime.now());
            aiModelRepository.save(model);
        });
    }

    private Integer extractTotalEpochFromModel(Long modelId) {
        return aiModelRepository.findById(modelId)
                .map(this::extractTotalEpoch)
                .orElse(0);
    }

    private Integer extractTotalEpoch(AiModel model) {
        if (model.getHyperparameters() == null) {
            return 0;
        }
        Object value = model.getHyperparameters().get("epochs");
        Integer parsed = toInt(value);
        return parsed == null ? 0 : parsed;
    }

    private String appendLog(String existingLogs, String line) {
        String nextLine = LocalDateTime.now() + " - " + line;
        if (existingLogs == null || existingLogs.isBlank()) {
            return nextLine;
        }
        return existingLogs + System.lineSeparator() + nextLine;
    }

    private record AiSpringProgressResponse(
            String status,
            Integer currentEpoch,
            Integer progressPercent,
            List<String> logs,
            Map<String, Object> metrics,
            String weightsPath
    ) {}
}
