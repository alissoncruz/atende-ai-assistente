package com.atendeai.ai.domain.model;

import java.util.ArrayList;
import java.util.List;

public final class FaqWindow {

  private FaqWindow() {}

  public static List<FaqEntry> fit(List<FaqEntry> entries, int maxEntries, int maxCharacters) {
    if (maxEntries < 1 || maxCharacters < 1) {
      throw new IllegalArgumentException("limite de faq invalido");
    }
    List<FaqEntry> fitted = new ArrayList<>();
    int used = 0;
    for (FaqEntry entry : entries) {
      if (fitted.size() == maxEntries) {
        break;
      }
      if (used + entry.size() > maxCharacters) {
        break;
      }
      fitted.add(entry);
      used += entry.size();
    }
    return List.copyOf(fitted);
  }
}
