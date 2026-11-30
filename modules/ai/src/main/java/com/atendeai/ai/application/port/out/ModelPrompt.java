package com.atendeai.ai.application.port.out;

public record ModelPrompt(String instructions, String userText) {

  public ModelPrompt {
    if (instructions == null || userText == null || userText.isBlank()) {
      throw new IllegalArgumentException("prompt incompleto");
    }
  }
}
