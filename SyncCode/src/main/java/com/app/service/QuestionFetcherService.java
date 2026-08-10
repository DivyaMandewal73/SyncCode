package com.app.service;

import com.app.dto.CodingQuestionDTO;
import com.app.dto.McqQuestionResponseDTO;
import com.app.dto.PracticeQuestionResponseDTO;
import com.app.entity.PracticeSession;
import com.app.util.constant.Difficulty;
import java.util.List;

public interface QuestionFetcherService {
    PracticeQuestionResponseDTO fetchQuestion(String questionId, String questionType, PracticeSession session);
    List<CodingQuestionDTO> getCodingQuestionsByDifficulty(Difficulty difficulty, String topic, int count);
    List<McqQuestionResponseDTO> getMcqQuestionsByDifficulty(Difficulty difficulty, String topic, int count);
    List<McqQuestionResponseDTO> getAllMcqQuestions(String topic, int count); // For adaptive selection
}