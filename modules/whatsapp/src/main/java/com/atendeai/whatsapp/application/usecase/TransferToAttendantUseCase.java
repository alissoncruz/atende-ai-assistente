package com.atendeai.whatsapp.application.usecase;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.ConversationTransferred;
import com.atendeai.whatsapp.DeliveryMetrics;
import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.application.port.in.ReplyAsAttendant;
import com.atendeai.whatsapp.application.port.in.ReturnConversationToBot;
import com.atendeai.whatsapp.application.port.in.TransferToAttendant;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppEvents;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.domain.model.AttendanceMode;
import com.atendeai.whatsapp.domain.model.Conversation;
import java.util.UUID;

public final class TransferToAttendantUseCase
    implements TransferToAttendant, ReplyAsAttendant, ReturnConversationToBot {

  private final TenantSession session;
  private final ChannelDirectory channels;
  private final WhatsAppStore store;
  private final WhatsAppEvents events;
  private final OutboundDelivery delivery;
  private final DeliveryMetrics metrics;

  public TransferToAttendantUseCase(
      TenantSession session,
      ChannelDirectory channels,
      WhatsAppStore store,
      WhatsAppEvents events,
      OutboundDelivery delivery,
      DeliveryMetrics metrics) {
    this.session = session;
    this.channels = channels;
    this.store = store;
    this.events = events;
    this.delivery = delivery;
    this.metrics = metrics;
  }

  @Override
  public void transfer(HandoffRequested handoff) {
    metrics.handoff(handoff.tenantId());
    TenantId tenantId = TenantId.of(handoff.tenantId());
    Conversation conversation = require(tenantId, handoff.conversationId()).withMode(AttendanceMode.HUMAN);
    session.open(tenantId, () -> store.updateMode(conversation));
    delivery.deliver(tenantId, conversation, requirePhone(tenantId), "handoff", handoff.text());
    session.open(
        tenantId,
        () -> events.publishTransferred(new ConversationTransferred(tenantId.value(), conversation.id())));
  }

  @Override
  public void reply(TenantId tenantId, UUID conversationId, String text) {
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException("resposta do atendente ausente");
    }
    Conversation conversation = require(tenantId, conversationId);
    if (conversation.notifiesBot()) {
      throw new IllegalStateException("conversa ainda esta com a ia");
    }
    delivery.deliver(tenantId, conversation, requirePhone(tenantId), "attendant", text.trim());
  }

  @Override
  public void returnToBot(TenantId tenantId, UUID conversationId) {
    Conversation conversation = require(tenantId, conversationId).withMode(AttendanceMode.BOT);
    session.open(tenantId, () -> store.updateMode(conversation));
  }

  private Conversation require(TenantId tenantId, UUID conversationId) {
    java.util.concurrent.atomic.AtomicReference<Conversation> found = new java.util.concurrent.atomic.AtomicReference<>();
    session.open(
        tenantId,
        () ->
            found.set(
                store
                    .findById(tenantId, conversationId)
                    .orElseThrow(() -> new IllegalStateException("conversa ausente"))));
    return found.get();
  }

  private String requirePhone(TenantId tenantId) {
    return channels
        .phoneNumberIdOf(tenantId)
        .orElseThrow(() -> new IllegalStateException("numero do canal ausente"));
  }
}
