package com.app.serviceImpl;


import com.app.dto.CodeExecutionDTO;
import com.app.dto.CodeExecutionResultDTO; // <-- ADDED
import com.app.dto.ExecutorRequest;
import com.app.dto.ExecutorResponse;
import com.app.entity.*;
import com.app.exception.ResourceNotFoundException;
import com.app.repository.CodingQuestionRepository;
import com.app.repository.RoomRepository;
import com.app.repository.SubmissionRepository;
import com.app.repository.TestCaseRepository;
import com.app.service.CodeExecutionService;
import com.app.service.UserService;
import com.app.util.constant.Status;
import com.app.util.constant.SubmissionStatus;
import org.json.JSONObject;
import kong.unirest.HttpResponse;
import kong.unirest.JsonNode;
import kong.unirest.Unirest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestTemplate;
import com.app.dto.ExecutorRequest;
import com.app.dto.ExecutorResponse;

import java.time.LocalDateTime;
import java.util.List;

@Service
// Service implementation that sends submitted code to an external executor
// and processes execution results before returning or saving a submission.
public class CodeExecutionServiceImpl implements CodeExecutionService {

        @Value("${executor.url}")
        private String executorUrl;

        @Autowired
        private RestTemplate restTemplate;

    private final CodingQuestionRepository codingQuestionRepository;
    private final TestCaseRepository testCaseRepository;
    private final SubmissionRepository submissionRepository;
    private final UserService userService;
    private final RoomRepository roomRepository;

    public CodeExecutionServiceImpl(CodingQuestionRepository codingQuestionRepository,
                             TestCaseRepository testCaseRepository,
                             SubmissionRepository submissionRepository,
                             UserService userService,
                             RoomRepository roomRepository) {

        this.codingQuestionRepository = codingQuestionRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.userService = userService;
        this.roomRepository = roomRepository;
    }


    @Override
    // Run code for the requested question using the first sample test case only.
    public CodeExecutionResultDTO runCode(CodeExecutionDTO request) {

        CodeExecutionResultDTO result = new CodeExecutionResultDTO();

        // Default values to indicate failure unless execution succeeds.
        result.setExitCode(-1);
        result.setTime(0.0);
        result.setMemory(0.0);

        try {

            // Fetch Question
        CodingQuestion codingQuestion =
                codingQuestionRepository.findById(request.getCodingQuestionId())
                        .orElseThrow(() ->
                                new RuntimeException("Question not found"));

        // Fetch First Sample Test Case
        TestCase sampleTest =
                testCaseRepository
                        .findFirstByCodingQuestionIdAndIsSampleTrue(
                                codingQuestion.getId())
                        .orElseThrow(() ->
                                new RuntimeException("Sample test case not found"));

        // Build Executor Request
        ExecutorRequest executorRequest =
                new ExecutorRequest(
                        request.getLanguage(),
                        request.getCode(),
                        sampleTest.getInputData()
                );

        // Call CodeExecutor
        ExecutorResponse executorResponse =
                restTemplate.postForObject(
                        executorUrl,
                        executorRequest,
                        ExecutorResponse.class
                );

        if (executorResponse == null) {
            result.setExitCode(1);
            result.setStderr("No response from CodeExecutor");
            return result;
        }

        // Copy response
        result.setStdout(executorResponse.getStdout());
        result.setStderr(executorResponse.getStderr());
        result.setCompileOutput(executorResponse.getCompileOutput());
        result.setExitCode(executorResponse.getExitCode());
        result.setTime(executorResponse.getTime());
        result.setMemory(executorResponse.getMemory());

        return result;

    } catch (Exception e) {

        e.printStackTrace();

        result.setExitCode(1);
        result.setStdout("");
        result.setCompileOutput("");
        result.setStderr(e.getMessage());
        result.setTime(0);
        result.setMemory(0);

        return result;
    }
}





    @Override
    // Submit code inside a room session, evaluate all test cases, and record a submission.
    public CodeExecutionResultDTO submitCode(
            CodeExecutionDTO request,
            int roomCode) {

        CodeExecutionResultDTO result = new CodeExecutionResultDTO();
        User user = userService.getCurrentUser();

        // Default values to indicate failure until evaluation completes.
        result.setExitCode(-1);
        result.setTime(0.0);
        result.setMemory(0.0);

        try {

            // ================= FETCH ROOM =================

        Room room = roomRepository.findByRoomCode(roomCode)
                .orElseThrow(() -> new RuntimeException("Room not found"));

        if (!room.getStatus().equals(Status.ACTIVE)) {
            throw new RuntimeException("Room is not active");
        }

        // ================= FETCH QUESTION =================

        CodingQuestion question =
                codingQuestionRepository.findById(request.getCodingQuestionId())
                        .orElseThrow(() -> new RuntimeException("Question not found"));

        // ================= ATTEMPT NUMBER =================

        int attempt =
                submissionRepository.countByUserIdAndRoomIdAndQuestionId(
                        user.getId(),
                        room.getId(),
                        question.getId()
                ) + 1;

        // ================= FETCH TEST CASES =================

        List<TestCase> testCases =
                testCaseRepository.findByCodingQuestionId(question.getId());

        int passed = 0;
        int total = testCases.size();

        Submission submission = new Submission();

        submission.setUser(user);
        submission.setRoom(room);
        submission.setQuestion(question);
        submission.setLanguage(request.getLanguage());
        submission.setSourceCode(request.getCode());
        submission.setAttemptNumber(attempt);
        submission.setSubmittedAt(LocalDateTime.now());

        // ================= EXECUTION LOOP =================

        for (TestCase tc : testCases) {

            String stdin = tc.getInputData();

            // ---- Build Executor Request ----

            ExecutorRequest executorRequest =
                    new ExecutorRequest(
                            request.getLanguage(),
                            request.getCode(),
                            stdin
                    );

            // ---- Call CodeExecutor ----

            ExecutorResponse run =
                    restTemplate.postForObject(
                            executorUrl,
                            executorRequest,
                            ExecutorResponse.class
                    );

            if (run == null) {

                submission.setStatus(SubmissionStatus.RUNTIME_ERROR);
                submission.setCompilerMessage("No response from CodeExecutor");
                submission.setScore(0);
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStderr("No response from CodeExecutor");

                return result;
            }
                System.out.println("===============================================================");
                System.out.println("Executor Response: " + run);
                 System.out.println("===============================================================");
            // ================= COMPILE ERROR =================

            String compileErr = run.getCompileOutput();

            if (compileErr != null && !compileErr.isBlank()) {
                System.out.println("===============================================================");
                System.out.println("Executor Response: " + run);
                 System.out.println("===============================================================");

                submission.setStatus(SubmissionStatus.COMPILATION_ERROR);
                submission.setCompilerMessage(compileErr);
                submission.setScore(0);
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStderr(compileErr);

                return result;
            }

            // ================= RUNTIME ERROR =================

            String stderr = run.getStderr();

            if (stderr == null) {
                stderr = "";
            }

            stderr = stderr.trim();

            if (!stderr.isEmpty()) {

                submission.setStatus(SubmissionStatus.RUNTIME_ERROR);
                submission.setCompilerMessage(stderr);
                submission.setScore(0);
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStderr(stderr);

                return result;
            }

            // ================= COMPARE OUTPUT =================

            String actual = normalize(run.getStdout());
            String expected = normalize(tc.getExpectedOutput());

            // ================= WRONG ANSWER =================

            if (!actual.equals(expected)) {

                submission.setStatus(SubmissionStatus.WRONG_ANSWER);
                submission.setScore(0);
                submission.setCompilerMessage(
                        "TestCase " + tc.getOrderIndex()
                                + " Failed\nExpected: " + expected
                                + "\nFound: " + actual
                );
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStdout(
                        "❌ Wrong Answer at TestCase " + tc.getOrderIndex()
                                + "\nExpected Output:\n" + expected
                                + "\n\nYour Output:\n" + actual
                );

                return result;
            }

            // ================= PASS =================

            passed++;

            submission.setExecutionTime(
                    Math.max(submission.getExecutionTime(), run.getTime()));

            submission.setMemoryUsed(
                    Math.max(submission.getMemoryUsed(), run.getMemory()));
        }

        // ================= ACCEPTED =================

        submission.setStatus(SubmissionStatus.ACCEPTED);
        submission.setScore(question.getPoints());
        submission.setPassedTestCases(passed);
        submission.setTotalTestCases(total);

        submissionRepository.save(submission);

        result.setPassedTestCases(passed);
        result.setTotalTestCases(total);
        result.setStdout("✅ Accepted");
        result.setExitCode(0);

        return result;

    } catch (Exception e) {

        e.printStackTrace();

        result.setExitCode(1);
        result.setStdout("");
        result.setCompileOutput("");
        result.setStderr(e.getMessage());
        result.setTime(0);
        result.setMemory(0);

        return result;
    }
}









       @Override
    // Submit code without a room context, evaluate all test cases, and record a submission.
    public CodeExecutionResultDTO submitCode(
            CodeExecutionDTO request) {

        CodeExecutionResultDTO result = new CodeExecutionResultDTO();
        User user = userService.getCurrentUser();
        result.setExitCode(-1);
        result.setTime(0.0);
        result.setMemory(0.0);

        try {

            // ================= FETCH QUESTION =================

        CodingQuestion question =
                codingQuestionRepository.findById(request.getCodingQuestionId())
                        .orElseThrow(() -> new RuntimeException("Question not found"));

        // ================= FETCH TEST CASES =================

        List<TestCase> testCases =
                testCaseRepository.findByCodingQuestionId(question.getId());

        int passed = 0;
        int total = testCases.size();

        Submission submission = new Submission();

        submission.setUser(user);
        submission.setQuestion(question);
        submission.setLanguage(request.getLanguage());
        submission.setSourceCode(request.getCode());
        submission.setSubmittedAt(LocalDateTime.now());

        // ================= EXECUTION LOOP =================

        for (TestCase tc : testCases) {

            String stdin = tc.getInputData();

            // ---- Build Executor Request ----

            ExecutorRequest executorRequest =
                    new ExecutorRequest(
                            request.getLanguage(),
                            request.getCode(),
                            stdin
                    );

            // ---- Call CodeExecutor ----

            ExecutorResponse run =
                    restTemplate.postForObject(
                            executorUrl,
                            executorRequest,
                            ExecutorResponse.class
                    );

            if (run == null) {

                submission.setStatus(SubmissionStatus.RUNTIME_ERROR);
                submission.setCompilerMessage("No response from CodeExecutor");
                submission.setScore(0);
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStderr("No response from CodeExecutor");

                return result;
            }

            // ================= COMPILE ERROR =================

            String compileErr = run.getCompileOutput();

            if (compileErr != null && !compileErr.isBlank()) {

                submission.setStatus(SubmissionStatus.COMPILATION_ERROR);
                submission.setCompilerMessage(compileErr);
                submission.setScore(0);
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStderr(compileErr);

                return result;
            }

            // ================= RUNTIME ERROR =================

            String stderr = run.getStderr();

            if (stderr == null) {
                stderr = "";
            }

            stderr = stderr.trim();

            if (!stderr.isEmpty()) {

                submission.setStatus(SubmissionStatus.RUNTIME_ERROR);
                submission.setCompilerMessage(stderr);
                submission.setScore(0);
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStderr(stderr);

                return result;
            }

            // ================= COMPARE OUTPUT =================

            String actual = normalize(run.getStdout());
            String expected = normalize(tc.getExpectedOutput());

            // ================= WRONG ANSWER =================

            if (!actual.equals(expected)) {

                submission.setStatus(SubmissionStatus.WRONG_ANSWER);
                submission.setScore(0);
                submission.setCompilerMessage(
                        "TestCase " + tc.getOrderIndex()
                                + " Failed\nExpected: " + expected
                                + "\nFound: " + actual
                );
                submissionRepository.save(submission);

                result.setExitCode(1);
                result.setStdout(
                        "❌ Wrong Answer at TestCase " + tc.getOrderIndex()
                                + "\nExpected Output:\n" + expected
                                + "\n\nYour Output:\n" + actual
                );

                return result;
            }

            // ================= PASS =================

            passed++;

            submission.setExecutionTime(
                    Math.max(submission.getExecutionTime(), run.getTime()));

            submission.setMemoryUsed(
                    Math.max(submission.getMemoryUsed(), run.getMemory()));
        }

        // ================= ACCEPTED =================

        submission.setStatus(SubmissionStatus.ACCEPTED);
        submission.setScore(question.getPoints());
        submission.setPassedTestCases(passed);
        submission.setTotalTestCases(total);

        submissionRepository.save(submission);

        result.setPassedTestCases(passed);
        result.setTotalTestCases(total);
        result.setStdout("✅ Accepted");
        result.setExitCode(0);

        return result;

    } catch (Exception e) {

        e.printStackTrace();

        result.setExitCode(1);
        result.setStdout("");
        result.setCompileOutput("");
        result.setStderr(e.getMessage());
        result.setTime(0);
        result.setMemory(0);

        return result;
    }
}

   
    // Normalize output by collapsing whitespace and trimming edges so output
    // comparisons ignore formatting differences like extra spaces or newlines.
    private String normalize(String output) {

        if (output == null) {
            return "";
        }

        return output
                .replaceAll("\\s+", " ")
                .trim();
    }

   
}