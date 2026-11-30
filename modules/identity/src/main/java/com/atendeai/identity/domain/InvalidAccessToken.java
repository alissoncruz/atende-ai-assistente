package com.atendeai.identity.domain;

public final class InvalidAccessToken extends RuntimeException {

  public InvalidAccessToken() {
    super("token invalido");
  }
}
