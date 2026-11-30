package com.atendeai.whatsapp.application;

public final class SendRejected extends RuntimeException {

  private final boolean retryable;

  public SendRejected(boolean retryable) {
    super(retryable ? "envio whatsapp falhou" : "envio whatsapp recusado");
    this.retryable = retryable;
  }

  public boolean retryable() {
    return retryable;
  }
}
