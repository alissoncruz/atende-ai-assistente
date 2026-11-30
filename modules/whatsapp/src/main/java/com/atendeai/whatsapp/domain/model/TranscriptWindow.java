package com.atendeai.whatsapp.domain.model;

import java.util.ArrayList;
import java.util.List;

public final class TranscriptWindow {

  private TranscriptWindow() {}

  public static List<String> clip(List<String> chronological, int maxMessages, int maxCharacters) {
    if (chronological == null || chronological.isEmpty() || maxMessages <= 0 || maxCharacters <= 0) {
      return List.of();
    }
    List<String> kept = new ArrayList<>();
    int used = 0;
    for (int index = chronological.size() - 1; index >= 0 && kept.size() < maxMessages; index--) {
      String line = chronological.get(index);
      if (line == null || line.isBlank()) {
        continue;
      }
      if (used + line.length() > maxCharacters) {
        if (kept.isEmpty()) {
          kept.add(line.substring(Math.max(0, line.length() - maxCharacters)));
        }
        break;
      }
      kept.add(line);
      used += line.length();
    }
    java.util.Collections.reverse(kept);
    return List.copyOf(kept);
  }
}
