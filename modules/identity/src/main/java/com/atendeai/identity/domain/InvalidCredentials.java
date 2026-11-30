package com.atendeai.identity.domain;

public final class InvalidCredentials extends RuntimeException {

  public InvalidCredentials() {
    super("credenciais invalidas");
  }
}
