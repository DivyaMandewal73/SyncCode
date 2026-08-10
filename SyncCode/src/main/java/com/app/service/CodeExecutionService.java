package com.app.service;

import com.app.dto.CodeExecutionDTO;
import com.app.dto.CodeExecutionResultDTO;

public interface CodeExecutionService {
//    CodeExecutionResultDTO executeCode(CodeExecutionDTO request);
//
//    CodeExecutionResultDTO executeCode1(CodeExecutionDTO request);

    CodeExecutionResultDTO runCode(CodeExecutionDTO request);


    CodeExecutionResultDTO submitCode(CodeExecutionDTO request,int roomCode);
    CodeExecutionResultDTO submitCode(CodeExecutionDTO request);
}
