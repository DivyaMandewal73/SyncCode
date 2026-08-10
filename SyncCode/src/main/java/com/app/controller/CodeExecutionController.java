package com.app.controller;

import com.app.dto.CodeExecutionDTO;
import com.app.dto.CodeExecutionResultDTO;
import com.app.service.CodeExecutionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CodeExecutionController {

    private final CodeExecutionService codeExecutionService;

    public CodeExecutionController(CodeExecutionService codeExecutionService) {
        this.codeExecutionService = codeExecutionService;
    }

    @PostMapping("/run")
    public ResponseEntity<CodeExecutionResultDTO> runCode(
            @Valid @RequestBody CodeExecutionDTO request) {

        CodeExecutionResultDTO result =
                codeExecutionService.runCode(request);

        return ResponseEntity.ok(result);
    }

    @PostMapping("/submit/{roomCode}")
    public ResponseEntity<CodeExecutionResultDTO> submitCode(
            @Valid @RequestBody CodeExecutionDTO request,
            @PathVariable int roomCode) {

        CodeExecutionResultDTO result =
                codeExecutionService.submitCode(request, roomCode);

        return ResponseEntity.ok(result);
    }
}