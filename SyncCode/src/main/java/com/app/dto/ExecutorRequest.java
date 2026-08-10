

package com.app.dto;

public class ExecutorRequest {

    private String language;
    private String sourceCode;
    private String stdin;

    public ExecutorRequest() {
    }

    public ExecutorRequest(String language,
                           String sourceCode,
                           String stdin) {
        this.language = language;
        this.sourceCode = sourceCode;
        this.stdin = stdin;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public String getStdin() {
        return stdin;
    }

    public void setStdin(String stdin) {
        this.stdin = stdin;
    }

}
