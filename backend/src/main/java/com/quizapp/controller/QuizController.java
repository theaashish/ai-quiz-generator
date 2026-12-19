package com.quizapp.controller;

import com.quizapp.dto.Quiz;
import com.quizapp.dto.QuizRequest;
import com.quizapp.dto.SubmitRequest;
import com.quizapp.service.AiQuizService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;


@RestController
@RequestMapping("/api/quiz")
@CrossOrigin(origins = "*")
public class QuizController {

    private final AiQuizService aiQuizService;

   
    public QuizController(AiQuizService aiQuizService) {
        this.aiQuizService = aiQuizService;
    }

   
    @PostMapping("/generate")
    public Quiz generate(@RequestBody QuizRequest request) {
        Quiz quiz = aiQuizService.generateQuiz(request);
       
        return aiQuizService.getQuizWithoutAnswers(quiz.getQuizId());
    }

    
    @PostMapping("/submit")
    public Map<String, Object> submit(@RequestBody SubmitRequest request) {
        return aiQuizService.submitAnswers(request);
    }
}
