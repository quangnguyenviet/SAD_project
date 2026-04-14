package com.example.core_management_service.controller;

import com.example.core_management_service.dto.response.UploadLabeledImageResponse;
import com.example.core_management_service.service.DataLabelingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/data-labeling")
@RequiredArgsConstructor
//@CrossOrigin(origins = "*")
public class DataLabelingController {

    private final DataLabelingService dataLabelingService;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadLabeledImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "datasetName", required = false) String datasetName,
            @RequestParam("annotations") String annotations
    ) {
        try {
            UploadLabeledImageResponse response = dataLabelingService.saveLabeledImage(file, datasetName, annotations);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Không thể lưu dữ liệu gán nhãn");
        }
    }
}
