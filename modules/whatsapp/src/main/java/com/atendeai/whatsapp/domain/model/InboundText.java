package com.atendeai.whatsapp.domain.model;

public record InboundText(String metaMessageId, String customerWaId, String text) {

  public InboundText {
    if (isBlank(metaMessageId) || isBlank(customerWaId) || isBlank(text)) {
      throw new IllegalArgumentException("mensagem de entrada incompleta");
    }
    metaMessageId = metaMessageId.trim();
    customerWaId = customerWaId.trim();
    text = text.trim();
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
