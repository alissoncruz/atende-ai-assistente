package com.atendeai.whatsapp.application.usecase;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.DeliveryMetrics;
import com.atendeai.whatsapp.MessageReceived;
import com.atendeai.whatsapp.application.port.in.ReceiveOutcome;
import com.atendeai.whatsapp.application.port.in.ReceiveWhatsAppMessage;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppEvents;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.domain.model.Conversation;
import com.atendeai.whatsapp.domain.model.InboundNotice;
import com.atendeai.whatsapp.domain.model.InboundText;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

public final class ReceiveWhatsAppMessageUseCase implements ReceiveWhatsAppMessage {

  private final ChannelDirectory channels;
  private final TenantSession session;
  private final WhatsAppStore store;
  private final WhatsAppEvents events;
  private final DeliveryMetrics metrics;

  public ReceiveWhatsAppMessageUseCase(
      ChannelDirectory channels,
      TenantSession session,
      WhatsAppStore store,
      WhatsAppEvents events,
      DeliveryMetrics metrics) {
    this.channels = channels;
    this.session = session;
    this.store = store;
    this.events = events;
    this.metrics = metrics;
  }

  @Override
  public ReceiveOutcome receive(InboundNotice notice) {
    Optional<TenantId> tenantId = channels.tenantOf(notice.phoneNumberId());
    if (tenantId.isEmpty()) {
      return ReceiveOutcome.UNKNOWN_CHANNEL;
    }
    AtomicReference<ReceiveOutcome> outcome = new AtomicReference<>();
    session.open(tenantId.get(), () -> outcome.set(storeAndMaybePublish(tenantId.get(), notice.message())));
    return outcome.get();
  }

  private ReceiveOutcome storeAndMaybePublish(TenantId tenantId, InboundText message) {
    Optional<Conversation> existing = store.findConversation(tenantId, message.customerWaId());
    Conversation conversation =
        existing.orElseGet(() -> Conversation.start(tenantId, message.customerWaId()));
    if (existing.isEmpty()) {
      store.saveConversation(conversation);
    }
    boolean inserted = store.insertMessage(tenantId, conversation, message);
    if (!inserted) {
      return ReceiveOutcome.DUPLICATE;
    }
    store.noteCustomerMessage(tenantId, conversation.id());
    metrics.received(tenantId.value());
    if (!conversation.notifiesBot()) {
      return ReceiveOutcome.STORED;
    }
    events.publish(
        new MessageReceived(
            tenantId.value(), conversation.id(), message.metaMessageId(), message.text()));
    return ReceiveOutcome.PUBLISHED;
  }
}
