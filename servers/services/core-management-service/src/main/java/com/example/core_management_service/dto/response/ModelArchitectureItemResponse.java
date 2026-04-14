package com.example.core_management_service.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ModelArchitectureItemResponse {
    private Long id;
    private String name;
    private String taskType;
}
