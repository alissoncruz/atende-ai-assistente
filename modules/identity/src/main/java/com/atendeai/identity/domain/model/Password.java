package com.atendeai.identity.domain.model;

public final class Password {

  public static final int MINIMUM = 8;
  public static final int MAXIMUM = 72;

  private Password() {}

  public static String requireAcceptable(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new IllegalArgumentException("senha ausente");
    }
    if (raw.length() < MINIMUM || raw.length() > MAXIMUM) {
      throw new IllegalArgumentException("senha fraca");
    }
    return raw;
  }
}
