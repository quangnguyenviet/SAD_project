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

        Path rootDir = resolveRootDir(model.getDatasetVersion().getStorageUrl());
        List<ModelResultItemResponse> items = collectImages(rootDir, limit);

        return new ModelResultResponse(
                model.getId(),
                model.getDatasetVersion().getId(),
                model.getDatasetVersion().getName(),
                rootDir.toString().replace('\\', '/'),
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

        Path rootDir = resolveRootDir(model.getDatasetVersion().getStorageUrl());
        Path target = rootDir.resolve(relativePath).normalize();
        if (!target.startsWith(rootDir)) {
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

    private List<ModelResultItemResponse> collectImages(Path rootDir, int limit) {
        if (limit <= 0) {
            return List.of();
        }

        List<ModelResultItemResponse> result = new ArrayList<>();
        List<String> splits = List.of("train", "val", "test");

        for (String split : splits) {
            Path splitDir = rootDir.resolve("images").resolve(split);
            if (!Files.exists(splitDir)) {
                continue;
            }
            try (var stream = Files.list(splitDir)) {
                stream.filter(Files::isRegularFile)
                        .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                        .forEach(path -> {
                            if (result.size() >= limit) {
                                return;
                            }
                            String relativePath = rootDir.relativize(path).toString().replace('\\', '/');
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
            if (result.size() >= limit) {
                break;
            }
        }

        return result;
    }
}
