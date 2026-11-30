package com.atendeai.shared;

public final class InvalidAccessToken extends RuntimeException {

  public InvalidAccessToken() {
    super("token invalido");
  }
}
