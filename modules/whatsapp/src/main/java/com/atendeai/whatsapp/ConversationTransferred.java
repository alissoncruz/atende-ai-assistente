package com.atendeai.whatsapp;

import com.atendeai.shared.DomainEvent;
import java.util.UUID;

public record ConversationTransferred(UUID tenantId, UUID conversationId) implements DomainEvent {

  public ConversationTransferred {
    if (tenantId == null || conversationId == null) {
      throw new IllegalArgumentException("transferencia incompleta");
    }
  }
}
