package com.app.dto;

import lombok.Data;

import java.util.List;

@Data
public class CodeExecutionResultDTO {

    // Judge0 Submission Token
    private String id;

    // Program Output
    private String stdout;

    // Runtime Error Output
    private String stderr;

    // Compilation Error Output
    private String compileOutput;

    // Judge0 Status
    private Integer statusId;
    private String statusDescription;

    // Exit Code
    private int exitCode;

    // Execution Time (seconds)
    private double time;

    // Memory Used (KB)
    private double memory;

    // Test Case Results
    private List<TestCaseExecutionResultDTO> testCaseResults;

    // Overall Result
    private int totalTestCases;
    private int passedTestCases;
}