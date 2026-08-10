package com.app.dto;

import com.app.util.constant.Difficulty;
import lombok.Data;

import java.util.List;

@Data
public class McqQuestionJsonDTO {
    private String title;
    private String description;
    private Difficulty difficulty;
    private int points;
    private int timeLimit;
    private List<McqOptionJsonDTO> options;
    private List<String> tags;
}

