package com.example.core_management_service.service;

import com.example.core_management_service.dto.request.StartRoiTrainingRequest;
import com.example.core_management_service.dto.request.CreateRoiDatasetVersionRequest;
import com.example.core_management_service.dto.response.DatasetVersionDetailResponse;
import com.example.core_management_service.dto.response.DatasetVersionItemResponse;
import com.example.core_management_service.entity.Annotation;
import com.example.core_management_service.entity.Dataset;
import com.example.core_management_service.entity.DatasetVersion;
import com.example.core_management_service.entity.Image;
import com.example.core_management_service.enums.DatasetNameEnum;
import com.example.core_management_service.repository.AnnotationRepository;
import com.example.core_management_service.repository.DatasetRepository;
import com.example.core_management_service.repository.DatasetVersionRepository;
import com.example.core_management_service.repository.ImageRepository;
import jakarta.transaction.Transactional;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;

@Service
@RequiredArgsConstructor
public class DatasetService {
    private final DatasetRepository datasetRepository;
    private final DatasetVersionRepository datasetVersionRepository;
        private final ImageRepository imageRepository;
        private final AnnotationRepository annotationRepository;

        @Value("${app.storage.dataset-versions-dir:uploads/dataset-versions}")
        private String datasetVersionsDir;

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

    public DatasetVersion findById(Long id) {
        return datasetVersionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset với id: " + id));
    }

        public DatasetVersionDetailResponse getRoiDatasetVersionDetail(Long id) {
                DatasetVersion version = findById(id);
                if (version.getDataset() == null || version.getDataset().getName() == null
                                || !DatasetNameEnum.ROI_DATASET.name().equals(version.getDataset().getName())) {
                        throw new IllegalArgumentException("Dataset version không thuộc ROI_DATASET: " + id);
                }

                return new DatasetVersionDetailResponse(
                                version.getId(),
                                version.getDataset().getId(),
                                version.getDataset().getName(),
                                version.getName(),
                                version.getTrainRatio(),
                                version.getValidationRatio(),
                                version.getTestRatio(),
                                version.getImageSize(),
                                version.getStorageUrl(),
                                version.getCreatedAt()
                );
        }

        @Transactional
        public DatasetVersion createRoiDatasetVersion(StartRoiTrainingRequest request) {
                return createRoiDatasetVersion(
                        request.getDatasetVersionName(),
                        request.getTrainRatio(),
                        request.getValidationRatio(),
                        request.getTestRatio(),
                        request.getImageSize()
                );
        }

        @Transactional
        public DatasetVersion createRoiDatasetVersion(CreateRoiDatasetVersionRequest request) {
                return createRoiDatasetVersion(
                        request.getDatasetVersionName(),
                        request.getTrainRatio(),
                        request.getValidationRatio(),
                        request.getTestRatio(),
                        request.getImageSize()
                );
        }

        @Transactional
        public DatasetVersion createRoiDatasetVersion(
                String datasetVersionName,
                Double trainRatio,
                Double validationRatio,
                Double testRatio,
                Integer imageSize
        ) {
                Dataset dataset = datasetRepository.findByName(DatasetNameEnum.ROI_DATASET.name())
                                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy dataset: " + DatasetNameEnum.ROI_DATASET.name()));

                if (datasetVersionName == null || datasetVersionName.isBlank()) {
                        throw new IllegalArgumentException("Vui lòng nhập tên dataset version mới");
                }
                if (trainRatio == null || validationRatio == null || testRatio == null) {
                        throw new IllegalArgumentException("Thiếu tỷ lệ train/validation/test");
                }
                if (imageSize == null) {
                        throw new IllegalArgumentException("Thiếu image size");
                }

                validateRatios(trainRatio, validationRatio, testRatio);

                if (datasetVersionRepository.existsByName(datasetVersionName)) {
                        throw new IllegalArgumentException("Dataset version name đã tồn tại: " + datasetVersionName);
                }

                PreparedDatasetVersion preparedDataset = buildYoloDatasetVersion(dataset, datasetVersionName, trainRatio, validationRatio, testRatio);

                DatasetVersion version = new DatasetVersion();
                version.setDataset(dataset);
                version.setName(datasetVersionName);
                version.setTrainRatio(trainRatio);
                version.setValidationRatio(validationRatio);
                version.setTestRatio(testRatio);
                version.setImageSize(imageSize);
                version.setStorageUrl(preparedDataset.storageUrl());
                return datasetVersionRepository.save(version);
        }

        private void validateRatios(Double train, Double val, Double test) {
                double sum = train + val + test;
                if (Math.abs(sum - 1.0) > 0.001) {
                        throw new IllegalArgumentException("Tổng train/validation/test phải bằng 1.0");
                }
        }

        private PreparedDatasetVersion buildYoloDatasetVersion(
                Dataset dataset,
                String datasetVersionName,
                Double trainRatio,
                Double validationRatio,
                Double testRatio
        ) {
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
                int trainCount = (int) Math.floor(total * trainRatio);
                int valCount = (int) Math.floor(total * validationRatio);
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
                                slugify(datasetVersionName) + "_" + System.currentTimeMillis()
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

}
