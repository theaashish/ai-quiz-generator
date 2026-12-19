package com.quizapp.dto.gemini;

import java.util.List;


public class GeminiRequest {
    private List<Content> contents;

    public GeminiRequest(String prompt) {
        Part part = new Part();
        part.text = prompt;
        Content content = new Content();
        content.parts = List.of(part);
        this.contents = List.of(content);
    }

    public List<Content> getContents() { return contents; }

    public static class Content {
        public List<Part> parts;
        public List<Part> getParts() { return parts; }
    }

    public static class Part {
        public String text;
        public String getText() { return text; }
    }
}
