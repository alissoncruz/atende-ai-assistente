package com.atendeai.whatsapp.application.usecase;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.OutboundKey;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.OutboundLedger.Claim;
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
    Claim claim = ledger.begin(tenantId, conversation.id(), key, text);
    if (claim == Claim.DONE) {
      return false;
    }
    if (claim == Claim.ALREADY_ACCEPTED) {
      ledger.markSent(tenantId, key, "");
      return true;
    }
    RuntimeException last = null;
    for (int attempt = 0; attempt < 3; attempt++) {
      String providerId;
      try {
        providerId = sender.send(phoneNumberId, conversation.customerWaId(), text);
      } catch (RuntimeException exception) {
        last = exception;
        ledger.markFailed(tenantId, key);
        continue;
      }
      if (providerId != null && !providerId.isBlank()) {
        ledger.remember(tenantId, key, providerId);
      }
      ledger.markSent(tenantId, key, providerId == null ? "" : providerId);
      return true;
    }
    throw new IllegalStateException("envio whatsapp falhou", last);
  }
}
