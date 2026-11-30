package com.atendeai.identity.domain.model;

public final class PasswordHash {

  private final String value;

  private PasswordHash(String value) {
    this.value = value;
  }

  public static PasswordHash of(String rawPassword, String hash) {
    if (hash == null || hash.isBlank()) {
      throw new IllegalArgumentException("hash ausente");
    }
    if (hash.equals(rawPassword)) {
      throw new IllegalArgumentException("hash igual a senha");
    }
    return new PasswordHash(hash);
  }

  public String value() {
    return value;
  }
}
