package com.quizapp.dto;

import java.util.Map;


public class SubmitRequest {
    private String quizId;
    private Map<Integer, String> answers;

    public String getQuizId() { return quizId; }
    public void setQuizId(String quizId) { this.quizId = quizId; }

    public Map<Integer, String> getAnswers() { return answers; }
    public void setAnswers(Map<Integer, String> answers) { this.answers = answers; }
}
