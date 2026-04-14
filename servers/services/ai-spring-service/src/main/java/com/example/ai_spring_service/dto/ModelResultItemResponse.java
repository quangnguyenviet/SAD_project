package com.example.ai_spring_service.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ModelResultItemResponse {
    private String split;
    private String fileName;
    private String imageUrl;
    private Integer width;
    private Integer height;
}
