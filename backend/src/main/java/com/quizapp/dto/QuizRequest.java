package com.quizapp.dto;


public class QuizRequest {
    private String topic;
    private String difficulty;   // "easy", "medium", or "hard"
    private int numQuestions;    // 5 or 10

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public int getNumQuestions() { return numQuestions; }
    public void setNumQuestions(int numQuestions) { this.numQuestions = numQuestions; }
}
