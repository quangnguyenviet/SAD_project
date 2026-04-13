package com.example.core_management_service.service;

import com.example.core_management_service.dto.response.ModelResultItemResponse;
import com.example.core_management_service.dto.response.ModelResultResponse;
import com.example.core_management_service.entity.AiModel;
import com.example.core_management_service.repository.AiModelRepository;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoiTrainingResultService {

    private final AiModelRepository aiModelRepository;

    @Value("${app.storage.dataset-versions-dir:uploads/dataset-versions}")
    private String datasetVersionsDir;

    @Transactional
    public ModelResultResponse getModelResults(Long modelId, int limit) {
        AiModel model = aiModelRepository.findById(modelId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy model: " + modelId));
        if (model.getDatasetVersion() == null) {
            throw new IllegalArgumentException("Model chưa gắn dataset version");
        }

        Path resultRootDir = resolveResultRootDir(model);
        List<ModelResultItemResponse> items = collectImages(resultRootDir, limit);

        return new ModelResultResponse(
                model.getId(),
                model.getDatasetVersion().getId(),
                model.getDatasetVersion().getName(),
            resultRootDir.toString().replace('\\', '/'),
                items
        );
    }

    @Transactional
    public FileSystemResource loadModelResultFile(Long modelId, String relativePath) {
        AiModel model = aiModelRepository.findById(modelId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy model: " + modelId));
        if (model.getDatasetVersion() == null) {
            throw new IllegalArgumentException("Model chưa gắn dataset version");
        }

        Path resultRootDir = resolveResultRootDir(model);
        Path target = resultRootDir.resolve(relativePath).normalize();
        if (!target.startsWith(resultRootDir)) {
            throw new IllegalArgumentException("Đường dẫn không hợp lệ");
        }
        if (!Files.exists(target) || Files.isDirectory(target)) {
            throw new IllegalArgumentException("Không tìm thấy file");
        }
        return new FileSystemResource(target);
    }

    public String detectContentType(FileSystemResource resource) throws IOException {
        String detected = Files.probeContentType(resource.getFile().toPath());
        if (detected == null) {
            return "application/octet-stream";
        }
        return detected;
    }

    private Path resolveRootDir(String storageUrl) {
        Path path = Paths.get(storageUrl);
        if (path.isAbsolute()) {
            return path.normalize();
        }
        Path fallback = Paths.get(datasetVersionsDir).toAbsolutePath().normalize();
        Path resolved = fallback.resolve(storageUrl).normalize();
        if (Files.exists(path)) {
            return path.toAbsolutePath().normalize();
        }
        return resolved;
    }

    private Path resolveResultRootDir(AiModel model) {
        Path datasetRoot = resolveRootDir(model.getDatasetVersion().getStorageUrl());
        Path preferred = datasetRoot.resolve("runs").resolve("job_" + model.getId()).normalize();
        if (Files.exists(preferred) && Files.isDirectory(preferred)) {
            return preferred;
        }

        if (model.getWeightsPath() != null && !model.getWeightsPath().isBlank()) {
            Path weightsPath = Paths.get(model.getWeightsPath()).normalize();
            if (Files.exists(weightsPath)) {
                Path parent = weightsPath.getParent(); // .../weights
                if (parent != null && parent.getParent() != null && Files.isDirectory(parent.getParent())) {
                    return parent.getParent().normalize(); // .../runs/job_xxx
                }
            }
        }

        throw new IllegalArgumentException("Không tìm thấy thư mục kết quả runs/job_" + model.getId());
    }

    private List<ModelResultItemResponse> collectImages(Path rootDir, int limit) {
        if (limit <= 0) {
            return List.of();
        }

        List<ModelResultItemResponse> result = new ArrayList<>();
        try (var stream = Files.walk(rootDir, 4)) {
            stream.filter(Files::isRegularFile)
                    .filter(this::isImageFile)
                    .sorted(Comparator.comparing(path -> rootDir.relativize(path).toString().toLowerCase(Locale.ROOT)))
                    .limit(limit)
                    .forEach(path -> {
                        String relativePath = rootDir.relativize(path).toString().replace('\\', '/');
                        String split = path.getParent() == null
                                ? "result"
                                : rootDir.relativize(path.getParent()).toString().replace('\\', '/');
                        result.add(new ModelResultItemResponse(
                                split,
                                path.getFileName().toString(),
                                relativePath,
                                null,
                                null
                        ));
                    });
        } catch (IOException ignored) {
        }

        return result;
    }

    private boolean isImageFile(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".jpg")
                || name.endsWith(".jpeg")
                || name.endsWith(".png")
                || name.endsWith(".bmp")
                || name.endsWith(".webp");
    }
}
