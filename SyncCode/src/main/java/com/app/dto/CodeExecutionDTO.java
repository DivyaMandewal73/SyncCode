package com.app.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CodeExecutionDTO {

    @NotBlank(message = "Language is required")
    private String language;

    @NotBlank(message = "Code is required")
    private String code;

    @NotBlank(message = "Question ID is required")
    private String codingQuestionId;
}