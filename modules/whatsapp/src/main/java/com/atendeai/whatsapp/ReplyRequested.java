package com.atendeai.whatsapp;

import com.atendeai.shared.DomainEvent;
import java.util.UUID;

public record ReplyRequested(UUID tenantId, UUID conversationId, String text) implements DomainEvent {

  public ReplyRequested {
    if (tenantId == null || conversationId == null || text == null || text.isBlank()) {
      throw new IllegalArgumentException("resposta incompleta");
    }
  }
}
