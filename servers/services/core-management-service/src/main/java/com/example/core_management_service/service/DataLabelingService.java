package com.example.core_management_service.service;

import com.example.core_management_service.dto.request.BoundingBoxRequest;
import com.example.core_management_service.dto.response.UploadLabeledImageResponse;
import com.example.core_management_service.entity.Annotation;
import com.example.core_management_service.entity.Dataset;
import com.example.core_management_service.entity.Image;
import com.example.core_management_service.entity.LabelClass;
import com.example.core_management_service.entity.enums.DatasetType;
import com.example.core_management_service.repository.AnnotationRepository;
import com.example.core_management_service.repository.DatasetRepository;
import com.example.core_management_service.repository.ImageRepository;
import com.example.core_management_service.repository.LabelClassRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class DataLabelingService {

    private final DatasetRepository datasetRepository;
    private final ImageRepository imageRepository;
    private final AnnotationRepository annotationRepository;
    private final LabelClassRepository labelClassRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.storage.upload-dir:uploads/annotations}")
    private String uploadDir;

    @Transactional
    public UploadLabeledImageResponse saveLabeledImage(
            MultipartFile file,
            String datasetName,
            String annotationsJson
    ) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File ảnh là bắt buộc");
        }

        String safeDatasetName = (datasetName == null || datasetName.isBlank())
                ? "CCCD_Dataset_v2"
                : datasetName.trim();

        List<BoundingBoxRequest> boxes = parseAnnotations(annotationsJson);
        if (boxes.isEmpty()) {
            throw new IllegalArgumentException("Danh sách bounding box không được rỗng");
        }

        byte[] fileBytes;
        try {
            fileBytes = file.getBytes();
        } catch (IOException e) {
            throw new RuntimeException("Không thể đọc file ảnh", e);
        }

        BufferedImage bufferedImage;
        try {
            bufferedImage = javax.imageio.ImageIO.read(new ByteArrayInputStream(fileBytes));
            if (bufferedImage == null) {
                throw new IllegalArgumentException("File upload không phải ảnh hợp lệ");
            }
        } catch (IOException e) {
            throw new RuntimeException("Không thể parse thông tin ảnh", e);
        }

        Dataset dataset = datasetRepository.findByName(safeDatasetName)
                .orElseGet(() -> {
                    Dataset newDataset = new Dataset();
                    newDataset.setName(safeDatasetName);
                    newDataset.setType(DatasetType.OBJECT_DETECTION);
                    return datasetRepository.save(newDataset);
                });

        String storagePath = storeFile(fileBytes, file.getOriginalFilename());

        Image image = new Image();
        image.setDataset(dataset);
        image.setFileName(resolveFileName(file.getOriginalFilename()));
        image.setStoragePath(storagePath);
        image.setWidth(bufferedImage.getWidth());
        image.setHeight(bufferedImage.getHeight());
        Image savedImage = imageRepository.save(image);

        for (BoundingBoxRequest box : boxes) {
            LabelClass resolvedLabelClass = labelClassRepository.findByNameIgnoreCase(box.getLabelClass())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy label class: " + box.getLabelClass()));

            Annotation annotation = new Annotation();
            annotation.setImage(savedImage);
            annotation.setLabelClass(resolvedLabelClass);
            annotation.setBboxX(box.getBboxX());
            annotation.setBboxY(box.getBboxY());
            annotation.setBboxWidth(box.getBboxWidth());
            annotation.setBboxHeight(box.getBboxHeight());
            annotationRepository.save(annotation);
        }

        return new UploadLabeledImageResponse(
                savedImage.getId(),
                dataset.getId(),
                dataset.getName(),
                boxes.size(),
                storagePath
        );
    }

    private List<BoundingBoxRequest> parseAnnotations(String annotationsJson) {
        if (annotationsJson == null || annotationsJson.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(annotationsJson, new TypeReference<>() {});
        } catch (IOException e) {
            throw new IllegalArgumentException("Dữ liệu annotations không hợp lệ", e);
        }
    }

    private String storeFile(byte[] fileBytes, String originalFilename) {
        String fileName = resolveFileName(originalFilename);
        String dayFolder = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        Path directory = Paths.get(uploadDir, dayFolder);
        Path targetPath = directory.resolve(UUID.randomUUID() + "_" + fileName);

        try {
            Files.createDirectories(directory);
            Files.write(targetPath, fileBytes);
        } catch (IOException e) {
            throw new RuntimeException("Không thể lưu file ảnh", e);
        }

        return targetPath.toString().replace('\\', '/');
    }

    private String resolveFileName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "image.png";
        }
        return Paths.get(originalFilename).getFileName().toString();
    }
}
