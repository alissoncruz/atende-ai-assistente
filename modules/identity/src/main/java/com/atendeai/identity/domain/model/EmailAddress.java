package com.atendeai.identity.domain.model;

import java.util.Locale;

public final class EmailAddress {

  private final String value;

  private EmailAddress(String value) {
    this.value = value;
  }

  public static EmailAddress parse(String raw) {
    String normalized = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    int at = normalized.indexOf('@');
    if (at <= 0 || at != normalized.lastIndexOf('@')) {
      throw new IllegalArgumentException("e-mail invalido");
    }
    String domain = normalized.substring(at + 1);
    if (domain.isBlank() || !domain.contains(".") || domain.startsWith(".") || domain.endsWith(".")) {
      throw new IllegalArgumentException("e-mail invalido");
    }
    return new EmailAddress(normalized);
  }

  public String value() {
    return value;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof EmailAddress email && value.equals(email.value);
  }

  @Override
  public int hashCode() {
    return value.hashCode();
  }
}
