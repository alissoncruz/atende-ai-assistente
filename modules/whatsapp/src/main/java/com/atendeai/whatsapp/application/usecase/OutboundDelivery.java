package com.atendeai.whatsapp.application.usecase;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.DeliveryMetrics;
import com.atendeai.whatsapp.application.OutboundKey;
import com.atendeai.whatsapp.application.Pause;
import com.atendeai.whatsapp.application.SendRejected;
import com.atendeai.whatsapp.application.port.out.CustomerCareWindow;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.OutboundLedger.Claim;
import com.atendeai.whatsapp.application.port.out.WhatsAppSender;
import com.atendeai.whatsapp.domain.model.Conversation;
import java.time.Duration;

public final class OutboundDelivery {

  private static final Duration[] BACKOFF = {
    Duration.ofSeconds(1), Duration.ofSeconds(4), Duration.ofSeconds(16)
  };

  private final OutboundLedger ledger;
  private final WhatsAppSender sender;
  private final CustomerCareWindow window;
  private final Pause pause;
  private final DeliveryMetrics metrics;

  public OutboundDelivery(
      OutboundLedger ledger,
      WhatsAppSender sender,
      CustomerCareWindow window,
      Pause pause,
      DeliveryMetrics metrics) {
    this.ledger = ledger;
    this.sender = sender;
    this.window = window;
    this.pause = pause;
    this.metrics = metrics;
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
    for (int attempt = 0; attempt < BACKOFF.length; attempt++) {
      if (!window.open(tenantId, conversation.id())) {
        ledger.markFailed(tenantId, key);
        metrics.sendFailed(tenantId.value());
        throw new IllegalStateException("fora_da_janela");
      }
      String providerId;
      try {
        providerId = sender.send(phoneNumberId, conversation.customerWaId(), text);
      } catch (SendRejected rejected) {
        last = rejected;
        ledger.markFailed(tenantId, key);
        metrics.sendFailed(tenantId.value());
        if (!rejected.retryable() || attempt == BACKOFF.length - 1) {
          break;
        }
        pause.await(BACKOFF[attempt]);
        continue;
      } catch (RuntimeException exception) {
        ledger.markFailed(tenantId, key);
        metrics.sendFailed(tenantId.value());
        throw exception;
      }
      if (providerId != null && !providerId.isBlank()) {
        ledger.remember(tenantId, key, providerId);
      }
      ledger.markSent(tenantId, key, providerId == null ? "" : providerId);
      metrics.sent(tenantId.value());
      return true;
    }
    throw new IllegalStateException("envio whatsapp falhou", last);
  }
}
