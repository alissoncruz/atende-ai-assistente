package com.atendeai.whatsapp.application.usecase;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.OutboundKey;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.WhatsAppSender;
import com.atendeai.whatsapp.domain.model.Conversation;

public final class OutboundDelivery {

  private final OutboundLedger ledger;
  private final WhatsAppSender sender;

  public OutboundDelivery(OutboundLedger ledger, WhatsAppSender sender) {
    this.ledger = ledger;
    this.sender = sender;
  }

  public boolean deliver(TenantId tenantId, Conversation conversation, String phoneNumberId, String kind, String text) {
    String key = OutboundKey.of(kind, conversation.id(), text);
    if (!ledger.begin(tenantId, conversation.id(), key, text)) {
      return false;
    }
    RuntimeException last = null;
    for (int attempt = 0; attempt < 3; attempt++) {
      try {
        String providerId = sender.send(phoneNumberId, conversation.customerWaId(), text);
        ledger.markSent(tenantId, key, providerId == null ? "" : providerId);
        return true;
      } catch (RuntimeException exception) {
        last = exception;
        ledger.markFailed(tenantId, key);
      }
    }
    throw new IllegalStateException("envio whatsapp falhou", last);
  }
}
