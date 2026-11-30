package com.atendeai.ai.application.port.out;

public record ModelAnswer(boolean known, String text) {

  public static ModelAnswer known(String text) {
    return new ModelAnswer(true, text);
  }

  public static ModelAnswer unknown() {
    return new ModelAnswer(false, "");
  }
}
