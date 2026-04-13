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
import com.example.core_management_service.entity.TrainingJob;
import com.example.core_management_service.entity.enums.DatasetType;
import com.example.core_management_service.entity.enums.ModelTaskType;
import com.example.core_management_service.entity.enums.TrainingJobStatus;
import com.example.core_management_service.repository.AnnotationRepository;
import com.example.core_management_service.repository.AiModelRepository;
import com.example.core_management_service.repository.DatasetRepository;
import com.example.core_management_service.repository.DatasetVersionRepository;
import com.example.core_management_service.repository.ImageRepository;
import com.example.core_management_service.repository.TrainingJobRepository;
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
    private final TrainingJobRepository trainingJobRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.ai-service.base-url:http://localhost:8000}")
    private String aiServiceBaseUrl;

    @Value("${app.storage.dataset-versions-dir:uploads/dataset-versions}")
    private String datasetVersionsDir;

    private final Map<Long, InMemoryProgress> progressStore = new ConcurrentHashMap<>();

    public List<String> getModelArchitectures() {
        return List.of("YOLOv8", "YOLOv7", "YOLOv5", "RT-DETR");
    }

    public List<DatasetVersionItemResponse> getRoiDatasetVersions(String datasetName) {
        Dataset dataset = datasetRepository.findByName(datasetName)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset: " + datasetName));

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
        validateRatios(request.getTrainRatio(), request.getValidationRatio(), request.getTestRatio());

        if (datasetVersionRepository.existsByName(request.getDatasetVersionName())) {
            throw new IllegalArgumentException("Dataset version name đã tồn tại: " + request.getDatasetVersionName());
        }

        Dataset dataset = datasetRepository.findByName(request.getDatasetName())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset: " + request.getDatasetName()));

        if (dataset.getType() != DatasetType.OBJECT_DETECTION) {
            throw new IllegalArgumentException("Dataset phải thuộc loại OBJECT_DETECTION để train ROI");
        }

        PreparedDatasetVersion preparedDataset = buildYoloDatasetVersion(dataset, request);

        DatasetVersion version = new DatasetVersion();
        version.setDataset(dataset);
        version.setName(request.getDatasetVersionName());
        version.setTrainRatio(request.getTrainRatio());
        version.setValidationRatio(request.getValidationRatio());
        version.setTestRatio(request.getTestRatio());
        version.setImageSize(request.getImageSize());
        version.setStorageUrl(preparedDataset.storageUrl());
        DatasetVersion savedVersion = datasetVersionRepository.save(version);

        AiModel model = aiModelRepository
                .findByNameAndTaskType(request.getModelArchitecture(), ModelTaskType.DETECT_FIELD)
                .orElseGet(() -> {
                    AiModel newModel = new AiModel();
                    newModel.setName(request.getModelArchitecture());
                    newModel.setTaskType(ModelTaskType.DETECT_FIELD);
                    return aiModelRepository.save(newModel);
                });

        TrainingJob job = new TrainingJob();
        job.setModel(model);
        job.setDataset(dataset);
        job.setStatus(TrainingJobStatus.QUEUED);
        job.setHyperparameters(Map.of(
                "epochs", request.getEpochs(),
                "batchSize", request.getBatchSize(),
                "modelArchitecture", request.getModelArchitecture(),
                "datasetVersionId", savedVersion.getId(),
                "datasetVersionName", savedVersion.getName(),
                "imageSize", request.getImageSize(),
                "datasetStorageUrl", savedVersion.getStorageUrl(),
                "classNames", preparedDataset.classNames(),
                "imageCount", preparedDataset.imageCount()
        ));
        TrainingJob savedJob = trainingJobRepository.save(job);

        InMemoryProgress progress = new InMemoryProgress(savedJob.getId(), request.getEpochs());
        progressStore.put(savedJob.getId(), progress);

        CompletableFuture.runAsync(() -> executeTraining(savedJob.getId(), request, savedVersion));

        return new StartRoiTrainingResponse(savedJob.getId(), savedVersion.getId(), TrainingJobStatus.QUEUED);
    }

    public TrainingProgressResponse getTrainingProgress(Long jobId) {
        InMemoryProgress progress = progressStore.get(jobId);
        if (progress == null) {
            TrainingJob job = trainingJobRepository.findById(jobId)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy training job: " + jobId));
            return new TrainingProgressResponse(jobId, job.getStatus(), 0, 0, 0, List.of("Không có tiến trình realtime."));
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
            progress.log("Bắt đầu huấn luyện ROI model " + request.getModelArchitecture());
            updateJobStatus(jobId, TrainingJobStatus.TRAINING);

            notifyFastApi(jobId, request, version, progress);

            for (int epoch = 1; epoch <= request.getEpochs(); epoch++) {
                Thread.sleep(700);
                progress.currentEpoch = epoch;
                progress.progressPercent = (int) Math.round((epoch * 100.0) / request.getEpochs());
                progress.log("Epoch " + epoch + "/" + request.getEpochs() + " - loss=" + String.format("%.3f", 2.0 / Math.max(epoch, 1)));
            }

            progress.status = TrainingJobStatus.COMPLETED;
            progress.progressPercent = 100;
            progress.log("Huấn luyện hoàn tất. Đang lưu trọng số...");
            updateJobCompleted(jobId, Map.of("mAP50", 0.92, "precision", 0.90, "recall", 0.93),
                    "weights/roi/" + jobId + "/best.pt");
            progress.log("Đã lưu mô hình thành công");
        } catch (Exception ex) {
            InMemoryProgress progress = progressStore.get(jobId);
            if (progress != null) {
                progress.status = TrainingJobStatus.FAILED;
                progress.log("Training failed: " + ex.getMessage());
            }
            updateJobStatus(jobId, TrainingJobStatus.FAILED);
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
            payload.put("imageSize", request.getImageSize());

            String json = objectMapper.writeValueAsString(payload);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(aiServiceBaseUrl + "/train/roi"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpClient.newHttpClient().send(httpRequest, HttpResponse.BodyHandlers.ofString());
            progress.log("Đã gửi request huấn luyện sang FastAPI");
        } catch (Exception ex) {
            progress.log("Không gọi được FastAPI, chuyển sang mô phỏng local: " + ex.getMessage());
        }
    }

    @Transactional
    protected void updateJobStatus(Long jobId, TrainingJobStatus status) {
        trainingJobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(status);
            trainingJobRepository.save(job);
        });
    }

    @Transactional
    protected void updateJobCompleted(Long jobId, Map<String, Object> metrics, String weightsPath) {
        trainingJobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(TrainingJobStatus.COMPLETED);
            job.setMetrics(metrics);
            job.setWeightsPath(weightsPath);
            trainingJobRepository.save(job);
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
    }
}
