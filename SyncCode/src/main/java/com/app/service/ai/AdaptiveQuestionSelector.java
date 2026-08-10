package com.app.service.ai;

import com.app.dto.CodingQuestionDTO;
import com.app.dto.McqQuestionResponseDTO;
import com.app.dto.RecommendationsDTO;
import com.app.entity.PracticeSession;
import com.app.util.constant.Difficulty;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface AdaptiveQuestionSelector {
    String selectNextCodingQuestion(PracticeSession session, List<CodingQuestionDTO> candidateQuestions,
                                    Set<String> usedQuestionIds);
    String selectNextMcqQuestion(PracticeSession session, List<McqQuestionResponseDTO> candidateQuestions,
                                 Set<String> usedQuestionIds);
    String selectNextCodingQuestion(PracticeSession session, List<CodingQuestionDTO> candidateQuestions,
                                    Set<String> usedQuestionIds, List<Map<String, Object>> codeHistory);
    String selectNextMcqQuestion(PracticeSession session, List<McqQuestionResponseDTO> candidateQuestions,
                                 Set<String> usedQuestionIds, List<Map<String, Object>> mcqHistory);
    Difficulty adjustDifficulty(PracticeSession session);
    RecommendationsDTO generateRecommendations(PracticeSession session);
}