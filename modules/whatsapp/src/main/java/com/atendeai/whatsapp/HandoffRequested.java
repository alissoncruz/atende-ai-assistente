package com.atendeai.whatsapp;

import com.atendeai.shared.DomainEvent;
import java.util.UUID;

public record HandoffRequested(UUID tenantId, UUID conversationId, String text) implements DomainEvent {

  public HandoffRequested {
    if (tenantId == null || conversationId == null || text == null || text.isBlank()) {
      throw new IllegalArgumentException("handoff incompleto");
    }
  }
}
