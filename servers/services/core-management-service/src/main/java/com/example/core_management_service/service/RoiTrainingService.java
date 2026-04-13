package com.example.core_management_service.service;

import com.example.core_management_service.dto.request.StartRoiTrainingRequest;
import com.example.core_management_service.dto.response.DatasetVersionItemResponse;
import com.example.core_management_service.dto.response.StartRoiTrainingResponse;
import com.example.core_management_service.dto.response.TrainingProgressResponse;
import com.example.core_management_service.entity.AiModel;
import com.example.core_management_service.entity.Annotation;
import com.example.core_management_service.entity.Dataset;
import com.example.core_management_service.entity.DatasetVersion;
import com.example.core_management_service.entity.Image;
import com.example.core_management_service.entity.enums.DatasetType;
import com.example.core_management_service.entity.enums.ModelTaskType;
import com.example.core_management_service.entity.enums.TrainingJobStatus;
import com.example.core_management_service.enums.DatasetNameEnum;
import com.example.core_management_service.repository.AnnotationRepository;
import com.example.core_management_service.repository.AiModelRepository;
import com.example.core_management_service.repository.DatasetRepository;
import com.example.core_management_service.repository.DatasetVersionRepository;
import com.example.core_management_service.repository.ImageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoiTrainingService {

    private final DatasetRepository datasetRepository;
    private final DatasetVersionRepository datasetVersionRepository;
    private final ImageRepository imageRepository;
    private final AnnotationRepository annotationRepository;
    private final AiModelRepository aiModelRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.ai-service.base-url:http://localhost:8000}")
    private String aiServiceBaseUrl;

    @Value("${app.storage.dataset-versions-dir:uploads/dataset-versions}")
    private String datasetVersionsDir;

    private final Map<Long, InMemoryProgress> progressStore = new ConcurrentHashMap<>();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public List<String> getModelArchitectures() {
        return List.of("YOLOv8", "YOLOv7", "YOLOv5", "RT-DETR");
    }

    public List<DatasetVersionItemResponse> getRoiDatasetVersions() {
        Dataset dataset = datasetRepository.findByName(DatasetNameEnum.ROI_DATASET.name())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset: " + DatasetNameEnum.ROI_DATASET.name()));

        return datasetVersionRepository.findByDatasetIdOrderByCreatedAtDesc(dataset.getId())
                .stream()
                .map(v -> new DatasetVersionItemResponse(
                        v.getId(),
                        dataset.getId(),
                        dataset.getName(),
                        v.getName(),
                        v.getTrainRatio(),
                        v.getValidationRatio(),
                        v.getTestRatio(),
                        v.getImageSize(),
                        v.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public StartRoiTrainingResponse startTrainingWithNewDatasetVersion(StartRoiTrainingRequest request) {
        Dataset dataset = datasetRepository.findByName(DatasetNameEnum.ROI_DATASET.name())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset: " + DatasetNameEnum.ROI_DATASET.name()));

        boolean useExistingVersion = Boolean.TRUE.equals(request.getUseExistingVersion());
        DatasetVersion savedVersion;
        PreparedDatasetVersion preparedDataset = null;

        if (useExistingVersion) {
            if (request.getDatasetVersionId() == null) {
                throw new IllegalArgumentException("Vui lòng chọn dataset version có sẵn");
            }
            savedVersion = datasetVersionRepository.findById(request.getDatasetVersionId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset version: " + request.getDatasetVersionId()));
//            if (savedVersion.getDataset() == null || !Objects.equals(savedVersion.getDataset().getId(), dataset.getId())) {
//                throw new IllegalArgumentException("Dataset version không thuộc ROI dataset mặc định");
//            }
        } else {
            if (request.getDatasetVersionName() == null || request.getDatasetVersionName().isBlank()) {
                throw new IllegalArgumentException("Vui lòng nhập tên dataset version mới");
            }
            if (request.getTrainRatio() == null || request.getValidationRatio() == null || request.getTestRatio() == null) {
                throw new IllegalArgumentException("Thiếu tỷ lệ train/validation/test");
            }
            if (request.getImageSize() == null) {
                throw new IllegalArgumentException("Thiếu image size");
            }

            validateRatios(request.getTrainRatio(), request.getValidationRatio(), request.getTestRatio());

            if (datasetVersionRepository.existsByName(request.getDatasetVersionName())) {
                throw new IllegalArgumentException("Dataset version name đã tồn tại: " + request.getDatasetVersionName());
            }

            preparedDataset = buildYoloDatasetVersion(dataset, request);

            DatasetVersion version = new DatasetVersion();
            version.setDataset(dataset);
            version.setName(request.getDatasetVersionName());
            version.setTrainRatio(request.getTrainRatio());
            version.setValidationRatio(request.getValidationRatio());
            version.setTestRatio(request.getTestRatio());
            version.setImageSize(request.getImageSize());
            version.setStorageUrl(preparedDataset.storageUrl());
            savedVersion = datasetVersionRepository.save(version);
        }

        Integer trainingImageSize = resolveTrainingImageSize(request, savedVersion);
        String modelName = "model_" + System.currentTimeMillis();

        AiModel model = new AiModel();
        model.setName(modelName);
        model.setTaskType(ModelTaskType.DETECT_FIELD);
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
        hyperparameters.put("useExistingVersion", useExistingVersion);
        if (preparedDataset != null) {
            hyperparameters.put("classNames", preparedDataset.classNames());
            hyperparameters.put("imageCount", preparedDataset.imageCount());
        }
        model.setHyperparameters(hyperparameters);
            model.setProgressPercent(0);
            model.setCurrentEpoch(0);
            model.setTotalEpoch(request.getEpochs());
            model.setLogs("Job đã được tạo và đang chờ xử lý...");
            model.setIsActive(false);
            AiModel savedModel = aiModelRepository.save(model);

            InMemoryProgress progress = new InMemoryProgress(savedModel.getId(), request.getEpochs());
            progressStore.put(savedModel.getId(), progress);

            CompletableFuture.runAsync(() -> executeTraining(savedModel.getId(), request, savedVersion));

            return new StartRoiTrainingResponse(savedModel.getId(), savedVersion.getId(), TrainingJobStatus.QUEUED);
    }

    public TrainingProgressResponse getTrainingProgress(Long jobId) {
        InMemoryProgress progress = progressStore.get(jobId);
        if (progress == null) {
            AiModel model = aiModelRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy model/training record: " + jobId));
            return new TrainingProgressResponse(
                jobId,
                model.getStatus(),
                model.getCurrentEpoch() == null ? 0 : model.getCurrentEpoch(),
                model.getTotalEpoch() == null ? 0 : model.getTotalEpoch(),
                model.getProgressPercent() == null ? 0 : model.getProgressPercent(),
                model.getLogs() == null || model.getLogs().isBlank()
                    ? List.of("Không có tiến trình realtime.")
                    : List.of(model.getLogs().split(System.lineSeparator()))
            );
        }

        return new TrainingProgressResponse(
                progress.jobId,
                progress.status,
                progress.currentEpoch,
                progress.totalEpoch,
                progress.progressPercent,
                List.copyOf(progress.logs)
        );
    }

    private void executeTraining(Long jobId, StartRoiTrainingRequest request, DatasetVersion version) {
        try {
            InMemoryProgress progress = progressStore.get(jobId);
            progress.status = TrainingJobStatus.TRAINING;
            progress.log("Bắt đầu huấn luyện ROI model " + request.getModelArchitecture() + " qua FastAPI");
            updateModelStatus(jobId, TrainingJobStatus.TRAINING);

            notifyFastApi(jobId, request, version, progress);

            boolean finished = false;
            int maxPoll = Math.max(1800, request.getEpochs() * 40);
            int pollCount = 0;

            while (!finished && pollCount < maxPoll) {
                Thread.sleep(1500);
                pollCount++;

                FastApiProgressResponse fastProgress = fetchFastApiProgress(jobId);
                if (fastProgress == null) {
                    continue;
                }

                progress.currentEpoch = fastProgress.currentEpoch();
                progress.progressPercent = fastProgress.progressPercent();
                progress.status = mapTrainingStatus(fastProgress.status());
                progress.replaceLogs(fastProgress.logs());
                updateModelProgress(jobId, progress);

                if (progress.status == TrainingJobStatus.COMPLETED) {
                    updateModelCompleted(
                            jobId,
                            fastProgress.metrics() == null ? Map.of() : fastProgress.metrics(),
                            fastProgress.weightsPath()
                    );
                    finished = true;
                } else if (progress.status == TrainingJobStatus.FAILED) {
                    updateModelStatus(jobId, TrainingJobStatus.FAILED);
                    finished = true;
                }
            }

            if (!finished) {
                progress.status = TrainingJobStatus.FAILED;
                progress.log("Quá thời gian chờ progress từ FastAPI");
                updateModelStatus(jobId, TrainingJobStatus.FAILED);
            }
        } catch (Exception ex) {
            InMemoryProgress progress = progressStore.get(jobId);
            if (progress != null) {
                progress.status = TrainingJobStatus.FAILED;
                progress.log("Training failed: " + ex.getMessage());
            }
            updateModelStatus(jobId, TrainingJobStatus.FAILED);
        }
    }

    private void notifyFastApi(Long jobId, StartRoiTrainingRequest request, DatasetVersion version, InMemoryProgress progress) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("jobId", jobId);
            payload.put("datasetVersionId", version.getId());
            payload.put("datasetVersionName", version.getName());
            payload.put("datasetStorageUrl", version.getStorageUrl());
            payload.put("dataYamlPath", version.getStorageUrl() + "/data.yaml");
            payload.put("modelArchitecture", request.getModelArchitecture());
            payload.put("epochs", request.getEpochs());
            payload.put("batchSize", request.getBatchSize());
            payload.put("imageSize", resolveTrainingImageSize(request, version));

            String json = objectMapper.writeValueAsString(payload);
                String payloadB64 = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(aiServiceBaseUrl + "/train/roi"))
                    .header("Content-Type", "application/json")
                    .header("X-Train-Payload-B64", payloadB64)
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("FastAPI trả về status " + response.statusCode() + ": " + response.body());
            }
            progress.log("Đã gửi request huấn luyện sang FastAPI");
        } catch (Exception ex) {
            throw new RuntimeException("Không gọi được FastAPI: " + ex.getMessage(), ex);
        }
    }

    private FastApiProgressResponse fetchFastApiProgress(Long jobId) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(aiServiceBaseUrl + "/train/roi/" + jobId + "/progress"))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return null;
            }

            Map<String, Object> payload = objectMapper.readValue(response.body(), Map.class);
            String status = String.valueOf(payload.getOrDefault("status", "QUEUED"));
            Integer currentEpoch = toInt(payload.get("currentEpoch"));
            Integer progressPercent = toInt(payload.get("progressPercent"));
            List<String> logs = (List<String>) payload.getOrDefault("logs", List.of());
            Map<String, Object> metrics = (Map<String, Object>) payload.getOrDefault("metrics", Map.of());
            String weightsPath = payload.get("weightsPath") == null ? null : String.valueOf(payload.get("weightsPath"));

            return new FastApiProgressResponse(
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

    private Integer resolveTrainingImageSize(StartRoiTrainingRequest request, DatasetVersion version) {
        if (request.getImageSize() != null) {
            return request.getImageSize();
        }
        if (version.getImageSize() != null) {
            return version.getImageSize();
        }
        return 640;
    }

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

    @Transactional
    protected void updateModelProgress(Long modelId, InMemoryProgress progress) {
        aiModelRepository.findById(modelId).ifPresent(model -> {
            model.setStatus(progress.status);
            model.setCurrentEpoch(progress.currentEpoch);
            model.setTotalEpoch(progress.totalEpoch);
            model.setProgressPercent(progress.progressPercent);
            model.setLogs(String.join(System.lineSeparator(), progress.logs));
            aiModelRepository.save(model);
        });
    }

    private void validateRatios(Double train, Double val, Double test) {
        double sum = train + val + test;
        if (Math.abs(sum - 1.0) > 0.001) {
            throw new IllegalArgumentException("Tổng train/validation/test phải bằng 1.0");
        }
    }

    private PreparedDatasetVersion buildYoloDatasetVersion(Dataset dataset, StartRoiTrainingRequest request) {
        List<Image> images = imageRepository.findByDatasetId(dataset.getId());
        if (images.isEmpty()) {
            throw new IllegalArgumentException("Dataset không có ảnh để tạo version");
        }

        Map<Long, Image> imageById = images.stream().collect(Collectors.toMap(Image::getId, i -> i));
        List<Annotation> annotations = annotationRepository.findByImageIdIn(imageById.keySet());

        Map<Long, List<Annotation>> annotationsByImageId = annotations.stream()
                .filter(a -> a.getImage() != null && a.getImage().getId() != null)
                .collect(Collectors.groupingBy(a -> a.getImage().getId()));

        List<String> classNames = annotations.stream()
                .map(Annotation::getLabelClass)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .distinct()
                .sorted()
                .toList();

        if (classNames.isEmpty()) {
            throw new IllegalArgumentException("Dataset chưa có annotation label_class để tạo định dạng YOLO");
        }

        Map<String, Integer> classToIndex = new LinkedHashMap<>();
        for (int i = 0; i < classNames.size(); i++) {
            classToIndex.put(classNames.get(i), i);
        }

        List<Image> shuffled = new ArrayList<>(images);
        Collections.shuffle(shuffled);

        int total = shuffled.size();
        int trainCount = (int) Math.floor(total * request.getTrainRatio());
        int valCount = (int) Math.floor(total * request.getValidationRatio());
        if (trainCount + valCount > total) {
            valCount = Math.max(0, total - trainCount);
        }
        int testCount = total - trainCount - valCount;
        if (testCount < 0) {
            testCount = 0;
        }

        List<Image> trainImages = shuffled.subList(0, trainCount);
        List<Image> valImages = shuffled.subList(trainCount, trainCount + valCount);
        List<Image> testImages = shuffled.subList(trainCount + valCount, total);

        Path rootDir = Paths.get(
                datasetVersionsDir,
                slugify(dataset.getName()),
                slugify(request.getDatasetVersionName()) + "_" + System.currentTimeMillis()
        ).toAbsolutePath().normalize();

        Path imagesTrainDir = rootDir.resolve("images/train");
        Path imagesValDir = rootDir.resolve("images/val");
        Path imagesTestDir = rootDir.resolve("images/test");
        Path labelsTrainDir = rootDir.resolve("labels/train");
        Path labelsValDir = rootDir.resolve("labels/val");
        Path labelsTestDir = rootDir.resolve("labels/test");

        try {
            Files.createDirectories(imagesTrainDir);
            Files.createDirectories(imagesValDir);
            Files.createDirectories(imagesTestDir);
            Files.createDirectories(labelsTrainDir);
            Files.createDirectories(labelsValDir);
            Files.createDirectories(labelsTestDir);

            copySplitToYolo(trainImages, annotationsByImageId, classToIndex, imagesTrainDir, labelsTrainDir);
            copySplitToYolo(valImages, annotationsByImageId, classToIndex, imagesValDir, labelsValDir);
            copySplitToYolo(testImages, annotationsByImageId, classToIndex, imagesTestDir, labelsTestDir);

            writeDataYaml(rootDir, classNames);
            Files.writeString(rootDir.resolve("classes.txt"), String.join(System.lineSeparator(), classNames), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Không thể tạo dataset version theo chuẩn YOLO", e);
        }

        return new PreparedDatasetVersion(rootDir.toString().replace('\\', '/'), classNames, total);
    }

    private void copySplitToYolo(
            List<Image> images,
            Map<Long, List<Annotation>> annotationsByImageId,
            Map<String, Integer> classToIndex,
            Path imagesDir,
            Path labelsDir
    ) throws IOException {
        for (Image image : images) {
            Path sourceImagePath = resolveImagePath(image.getStoragePath());
            if (!Files.exists(sourceImagePath)) {
                throw new IllegalArgumentException("Không tìm thấy file ảnh nguồn: " + sourceImagePath);
            }

            String originalName = sanitizeFileName(image.getFileName());
            String targetName = image.getId() + "_" + originalName;
            Path targetImagePath = imagesDir.resolve(targetName);
            Files.copy(sourceImagePath, targetImagePath, StandardCopyOption.REPLACE_EXISTING);

            String labelFileName = stripExtension(targetName) + ".txt";
            Path labelPath = labelsDir.resolve(labelFileName);

            List<Annotation> imageAnnotations = annotationsByImageId.getOrDefault(image.getId(), List.of());
            List<String> lines = new ArrayList<>();

            int width = image.getWidth() == null ? 0 : image.getWidth();
            int height = image.getHeight() == null ? 0 : image.getHeight();
            if (width <= 0 || height <= 0) {
                BufferedImage bufferedImage = ImageIO.read(sourceImagePath.toFile());
                if (bufferedImage != null) {
                    width = bufferedImage.getWidth();
                    height = bufferedImage.getHeight();
                }
            }

            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Không xác định được kích thước ảnh: " + image.getFileName());
            }

            for (Annotation annotation : imageAnnotations) {
                if (annotation.getBboxX() == null
                        || annotation.getBboxY() == null
                        || annotation.getBboxWidth() == null
                        || annotation.getBboxHeight() == null) {
                    continue;
                }

                Integer classIndex = classToIndex.get(annotation.getLabelClass());
                if (classIndex == null) {
                    continue;
                }

                double centerX = (annotation.getBboxX() + (annotation.getBboxWidth() / 2.0)) / width;
                double centerY = (annotation.getBboxY() + (annotation.getBboxHeight() / 2.0)) / height;
                double normW = annotation.getBboxWidth() / width;
                double normH = annotation.getBboxHeight() / height;

                lines.add(String.format(
                        Locale.US,
                        "%d %.6f %.6f %.6f %.6f",
                        classIndex,
                        clamp01(centerX),
                        clamp01(centerY),
                        clamp01(normW),
                        clamp01(normH)
                ));
            }

            Files.writeString(labelPath, String.join(System.lineSeparator(), lines), StandardCharsets.UTF_8);
        }
    }

    private void writeDataYaml(Path rootDir, List<String> classNames) throws IOException {
        String yaml = "path: " + rootDir.toString().replace('\\', '/') + System.lineSeparator()
                + "train: images/train" + System.lineSeparator()
                + "val: images/val" + System.lineSeparator()
                + "test: images/test" + System.lineSeparator()
                + "nc: " + classNames.size() + System.lineSeparator()
                + "names: [" + String.join(", ", classNames.stream().map(n -> "'" + n + "'").toList()) + "]" + System.lineSeparator();
        Files.writeString(rootDir.resolve("data.yaml"), yaml, StandardCharsets.UTF_8);
    }

    private Path resolveImagePath(String storagePath) {
        Path path = Paths.get(storagePath);
        if (path.isAbsolute()) {
            return path;
        }
        return Paths.get("").toAbsolutePath().resolve(path).normalize();
    }

    private double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private String stripExtension(String fileName) {
        int idx = fileName.lastIndexOf('.');
        if (idx <= 0) {
            return fileName;
        }
        return fileName.substring(0, idx);
    }

    private String sanitizeFileName(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String slugify(String value) {
        return value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    private record PreparedDatasetVersion(String storageUrl, List<String> classNames, Integer imageCount) {}

    private static class InMemoryProgress {
        private final Long jobId;
        private final Integer totalEpoch;
        private Integer currentEpoch;
        private Integer progressPercent;
        private TrainingJobStatus status;
        private final List<String> logs;

        private InMemoryProgress(Long jobId, Integer totalEpoch) {
            this.jobId = jobId;
            this.totalEpoch = totalEpoch;
            this.currentEpoch = 0;
            this.progressPercent = 0;
            this.status = TrainingJobStatus.QUEUED;
            this.logs = new ArrayList<>(List.of("Job đã được tạo và đang chờ xử lý..."));
        }

        private void log(String message) {
            logs.add(LocalDateTime.now() + " - " + message);
            if (logs.size() > 200) {
                logs.remove(0);
            }
        }

        private void replaceLogs(List<String> newLogs) {
            if (newLogs == null || newLogs.isEmpty()) {
                return;
            }
            this.logs.clear();
            if (newLogs.size() > 300) {
                this.logs.addAll(newLogs.subList(newLogs.size() - 300, newLogs.size()));
                return;
            }
            this.logs.addAll(newLogs);
        }
    }

    private record FastApiProgressResponse(
            String status,
            Integer currentEpoch,
            Integer progressPercent,
            List<String> logs,
            Map<String, Object> metrics,
            String weightsPath
    ) {}
}
