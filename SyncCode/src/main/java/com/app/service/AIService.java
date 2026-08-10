package com.app.service;

import com.app.dto.AIReviewRequest;
import com.app.dto.AIReviewResponse;

public interface AIService {
    AIReviewResponse getAIReview(AIReviewRequest request);
}
