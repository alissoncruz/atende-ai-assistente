package com.atendeai.whatsapp.application.usecase;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.ReplyRequested;
import com.atendeai.whatsapp.application.port.in.SendReply;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.domain.model.Conversation;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public final class SendReplyUseCase implements SendReply {

  private final TenantSession session;
  private final ChannelDirectory channels;
  private final WhatsAppStore store;
  private final OutboundDelivery delivery;

  public SendReplyUseCase(
      TenantSession session, ChannelDirectory channels, WhatsAppStore store, OutboundDelivery delivery) {
    this.session = session;
    this.channels = channels;
    this.store = store;
    this.delivery = delivery;
  }

  @Override
  public void send(ReplyRequested reply) {
    TenantId tenantId = TenantId.of(reply.tenantId());
    Conversation conversation = require(tenantId, reply.conversationId());
    delivery.deliver(tenantId, conversation, requirePhone(tenantId), "reply", reply.text());
  }

  private Conversation require(TenantId tenantId, UUID conversationId) {
    AtomicReference<Conversation> found = new AtomicReference<>();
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
