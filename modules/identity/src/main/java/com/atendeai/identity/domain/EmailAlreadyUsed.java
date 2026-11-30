package com.atendeai.identity.domain;

public final class EmailAlreadyUsed extends RuntimeException {

  public EmailAlreadyUsed() {
    super("e-mail ja usado");
  }
}
