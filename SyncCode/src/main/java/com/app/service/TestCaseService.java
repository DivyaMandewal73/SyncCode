package com.app.service;

import com.app.dto.TestCaseJsonDTO;
import com.app.dto.TestCaseJsonDTO;

import java.util.List;

public interface TestCaseService {
    TestCaseJsonDTO create(String questionId, TestCaseJsonDTO dto);
    TestCaseJsonDTO update(String id, TestCaseJsonDTO dto);
    void delete(String id);
    List<TestCaseJsonDTO> getByQuestionId(String questionId);
}
