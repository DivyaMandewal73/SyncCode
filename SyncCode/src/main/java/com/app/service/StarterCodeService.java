package com.app.service;

import com.app.dto.StarterCodeDTO;

import java.util.List;

public interface StarterCodeService {
    List<StarterCodeDTO> getStarterCodesByQuestionId(String questionId);

    StarterCodeDTO getStarterCodeByQuestionAndLanguage(String questionId, String language);

    void deleteStarterCode(String id);
}
