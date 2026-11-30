package com.atendeai.ai.domain.model;

import java.util.List;

public final class FaqPrompt {

  private FaqPrompt() {}

  public static String instructions(List<FaqEntry> entries, int maxEntries, int maxCharacters) {
    StringBuilder text = new StringBuilder("Responda só com o FAQ. Se não souber, responda UNKNOWN.\n");
    for (FaqEntry entry : FaqWindow.fit(entries, maxEntries, maxCharacters)) {
      text.append("P: ").append(entry.question()).append('\n');
      text.append("R: ").append(entry.answer()).append('\n');
    }
    return text.toString();
  }
}
