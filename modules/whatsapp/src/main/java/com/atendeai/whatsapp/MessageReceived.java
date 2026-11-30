package com.atendeai.whatsapp;

import com.atendeai.shared.DomainEvent;
import java.util.UUID;

public record MessageReceived(UUID tenantId, UUID conversationId, String metaMessageId, String text)
    implements DomainEvent {

  public MessageReceived {
    if (tenantId == null || conversationId == null) {
      throw new IllegalArgumentException("mensagem recebida incompleta");
    }
    if (metaMessageId == null || metaMessageId.isBlank() || text == null || text.isBlank()) {
      throw new IllegalArgumentException("mensagem recebida incompleta");
    }
  }
}
