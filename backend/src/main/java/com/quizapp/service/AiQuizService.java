package com.quizapp.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quizapp.dto.Question;
import com.quizapp.dto.Quiz;
import com.quizapp.dto.QuizRequest;
import com.quizapp.dto.SubmitRequest;
import com.quizapp.dto.gemini.GeminiRequest;
import com.quizapp.dto.gemini.GeminiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// @Service marks this as a "business logic" class. Spring creates ONE
// instance of it automatically and hands it to any class that asks for it
// in a constructor (see QuizController below) - this is called
// "dependency injection" and it's a core Spring concept.
@Service
public class AiQuizService {

    // These two values are read from application.properties at startup.
    // Never hardcode API keys directly in code - always pull them from config.
    @Value("${ai.api.key}")
    private String apiKey;

    @Value("${ai.api.url}")
    private String apiUrl;

    // In-memory storage: quizId -> Quiz (this is where correct answers live,
    // server-side only, so the browser never sees them until you submit).
    // ConcurrentHashMap is thread-safe, which matters because a real server
    // can handle multiple requests from different users at the same time.
    private final Map<String, Quiz> quizStore = new ConcurrentHashMap<>();

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ---- Called by the controller when the user clicks "Generate Quiz" ----
    public Quiz generateQuiz(QuizRequest request) {
        String prompt = buildPrompt(request);
        String aiResponseText = callAiApi(prompt);
        List<Question> questions = parseQuestions(aiResponseText);

        Quiz quiz = new Quiz();
        quiz.setQuizId(UUID.randomUUID().toString());
        quiz.setQuestions(questions);

        // Save the FULL quiz (with correct answers) on the server only
        quizStore.put(quiz.getQuizId(), quiz);

        return quiz;
    }

    // Returns a copy of the quiz with correctOption stripped out of every
    // question, so we never leak answers to the browser before submission.
    public Quiz getQuizWithoutAnswers(String quizId) {
        Quiz original = quizStore.get(quizId);
        if (original == null) return null;

        Quiz safeCopy = new Quiz();
        safeCopy.setQuizId(original.getQuizId());

        List<Question> safeQuestions = new ArrayList<>();
        for (Question q : original.getQuestions()) {
            Question safeQ = new Question();
            safeQ.setQuestion(q.getQuestion());
            safeQ.setOptions(q.getOptions());
            // correctOption intentionally left null here
            safeQuestions.add(safeQ);
        }
        safeCopy.setQuestions(safeQuestions);
        return safeCopy;
    }

    // ---- Called by the controller when the user clicks "Submit" ----
    public Map<String, Object> submitAnswers(SubmitRequest request) {
        Quiz quiz = quizStore.get(request.getQuizId());
        if (quiz == null) {
            throw new RuntimeException("Quiz not found or expired. Try generating a new quiz.");
        }

        int score = 0;
        List<Question> questions = quiz.getQuestions();
        for (int i = 0; i < questions.size(); i++) {
            String correct = questions.get(i).getCorrectOption();
            String submitted = request.getAnswers().get(i);
            if (correct != null && correct.equalsIgnoreCase(submitted)) {
                score++;
            }
        }

        // Clean up - we don't need this quiz anymore once it's graded
        quizStore.remove(request.getQuizId());

        Map<String, Object> result = new HashMap<>();
        result.put("score", score);
        result.put("total", questions.size());
        return result;
    }

    // ---- Builds the instruction text we send to Gemini ----
    private String buildPrompt(QuizRequest request) {
        return String.format("""
            Generate %d multiple-choice quiz questions on the topic "%s" at "%s" difficulty.
            Return ONLY valid JSON, no extra text, no markdown formatting, in exactly this format:
            [
              {
                "question": "...",
                "options": {"A": "...", "B": "...", "C": "...", "D": "..."},
                "correctOption": "A"
              }
            ]
            Make sure questions are varied and not the most commonly repeated ones on this topic.
            """, request.getNumQuestions(), request.getTopic(), request.getDifficulty());
    }

    // ---- Actually calls Gemini's REST API over HTTP ----
    private String callAiApi(String prompt) {
        String urlWithKey = apiUrl + "?key=" + apiKey;

        GeminiRequest requestBody = new GeminiRequest(prompt);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<GeminiRequest> entity = new HttpEntity<>(requestBody, headers);

        GeminiResponse response;
        try {
            response = restTemplate.postForObject(urlWithKey, entity, GeminiResponse.class);
        } catch (RestClientException e) {
            // This is the error you'll see if the API key is wrong/missing,
            // or you've hit Gemini's free tier rate limit.
            throw new RuntimeException(
                "Could not reach Gemini API. Check that ai.api.key in application.properties "
                + "is a real key (not the placeholder) and hasn't hit its rate limit. "
                + "Original error: " + e.getMessage(), e);
        }

        if (response == null || response.getCandidates() == null || response.getCandidates().isEmpty()) {
            throw new RuntimeException("Gemini API returned an empty response - try again.");
        }

        return response.getCandidates().get(0)
                .getContent()
                .getParts()
                .get(0)
                .getText();
    }

    // ---- Converts Gemini's raw text reply into real Question objects ----
    private List<Question> parseQuestions(String aiResponseText) {
        try {
            // Gemini sometimes wraps its JSON in ```json ... ``` - strip that if present
            String cleaned = aiResponseText.replaceAll("```json", "").replaceAll("```", "").trim();
            return Arrays.asList(objectMapper.readValue(cleaned, Question[].class));
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Gemini's response as JSON: " + e.getMessage(), e);
        }
    }
}
