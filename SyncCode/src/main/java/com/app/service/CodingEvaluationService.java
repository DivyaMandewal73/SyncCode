package com.app.service;

import com.app.dto.CodeExecutionResultDTO;
import com.app.dto.CodingEvaluationResult;

public interface CodingEvaluationService {
    CodingEvaluationResult evaluateSubmission(String questionId, String language, String sourceCode, int timeLimitSeconds);
//    boolean checkCompilation(String language, String sourceCode);
//    CodeExecutionResultDTO runCustomInput(String language, String sourceCode, String customInput);
}