package com.atendeai.ai.domain.model;

import java.util.Locale;

public record ReplyDecision(Kind kind, String text) {

  public static final String DEFAULT_FALLBACK = "Não tenho essa informação agora.";

  public static final String HANDOFF_TEXT = "Vou chamar um atendente.";

  public ReplyDecision {
    if (kind == null || text == null || text.isBlank()) {
      throw new IllegalArgumentException("decisao incompleta");
    }
  }

  public static boolean asksForHuman(String userText) {
    if (userText == null || userText.isBlank()) {
      return false;
    }
    String normalized = userText.toLowerCase(Locale.ROOT);
    return normalized.contains("atendente") || normalized.contains("humano");
  }

  public static ReplyDecision handoff() {
    return new ReplyDecision(Kind.HANDOFF, HANDOFF_TEXT);
  }

  public static ReplyDecision fromModel(boolean known, String answer, String fallbackText) {
    String fallback = fallbackText == null || fallbackText.isBlank() ? DEFAULT_FALLBACK : fallbackText.trim();
    if (!known || answer == null || answer.isBlank()) {
      return new ReplyDecision(Kind.FALLBACK, fallback);
    }
    return new ReplyDecision(Kind.ANSWER, answer.trim());
  }

  public enum Kind {
    ANSWER,
    FALLBACK,
    HANDOFF
  }
}
