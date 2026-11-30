package com.atendeai.whatsapp.domain.model;

public record InboundNotice(String phoneNumberId, InboundText message) {

  public InboundNotice {
    if (phoneNumberId == null || phoneNumberId.isBlank() || message == null) {
      throw new IllegalArgumentException("aviso de entrada incompleto");
    }
    phoneNumberId = phoneNumberId.trim();
  }
}
