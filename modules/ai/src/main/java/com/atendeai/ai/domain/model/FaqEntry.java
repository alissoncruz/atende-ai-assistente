package com.atendeai.ai.domain.model;

public record FaqEntry(String question, String answer) {

  public FaqEntry {
    if (question == null || question.isBlank() || answer == null || answer.isBlank()) {
      throw new IllegalArgumentException("faq incompleto");
    }
    question = question.trim();
    answer = answer.trim();
  }

  public int size() {
    return question.length() + answer.length();
  }
}
