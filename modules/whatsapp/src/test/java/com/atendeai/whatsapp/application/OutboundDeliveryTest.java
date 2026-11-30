package com.atendeai.whatsapp.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.OutboundLedger.Claim;
import com.atendeai.whatsapp.application.port.out.WhatsAppSender;
import com.atendeai.whatsapp.application.usecase.OutboundDelivery;
import com.atendeai.whatsapp.domain.model.Conversation;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class OutboundDeliveryTest {

  @Test
  void secondPassSkipsTheNetworkWhenTheProviderIdWasStoredBeforeSent() {
    MemoryLedger ledger = new MemoryLedger();
    AtomicInteger calls = new AtomicInteger();
    WhatsAppSender sender =
        (phoneNumberId, customerWaId, text) -> {
          calls.incrementAndGet();
          return "wamid.1";
        };
    OutboundDelivery delivery = new OutboundDelivery(ledger, sender);
    Conversation conversation = Conversation.start(TenantId.generate(), "5511900001111");
    ledger.crashAfterRemember = true;

    assertThatThrownBy(() -> delivery.deliver(conversation.tenantId(), conversation, "phone", "reply", "oi"))
        .isInstanceOf(IllegalStateException.class);
    assertThat(calls.get()).isEqualTo(1);
    assertThat(ledger.providerId).isEqualTo("wamid.1");
    assertThat(ledger.status).isEqualTo("pending");

    ledger.crashAfterRemember = false;
    delivery.deliver(conversation.tenantId(), conversation, "phone", "reply", "oi");

    assertThat(calls.get()).isEqualTo(1);
    assertThat(ledger.status).isEqualTo("sent");
  }

  @Test
  void retriesWhenTheSendFailsBeforeAnId() {
    MemoryLedger ledger = new MemoryLedger();
    AtomicInteger calls = new AtomicInteger();
    WhatsAppSender sender =
        (phoneNumberId, customerWaId, text) -> {
          if (calls.incrementAndGet() == 1) {
            throw new IllegalStateException("http 500");
          }
          return "wamid.2";
        };
    OutboundDelivery delivery = new OutboundDelivery(ledger, sender);
    Conversation conversation = Conversation.start(TenantId.generate(), "5511900002222");

    assertThat(delivery.deliver(conversation.tenantId(), conversation, "phone", "reply", "oi")).isTrue();
    assertThat(calls.get()).isEqualTo(2);
    assertThat(ledger.status).isEqualTo("sent");
  }

  private static final class MemoryLedger implements OutboundLedger {
    private String status;
    private String providerId;
    private boolean crashAfterRemember;

    @Override
    public Claim begin(TenantId tenantId, UUID conversationId, String outboundKey, String text) {
      if (status == null) {
        status = "pending";
        return Claim.SEND;
      }
      if (providerId != null && !providerId.isBlank()) {
        return Claim.ALREADY_ACCEPTED;
      }
      if ("sent".equals(status)) {
        return Claim.DONE;
      }
      return Claim.SEND;
    }

    @Override
    public void remember(TenantId tenantId, String outboundKey, String providerMessageId) {
      providerId = providerMessageId;
      if (crashAfterRemember) {
        throw new IllegalStateException("processo caiu");
      }
    }

    @Override
    public void markSent(TenantId tenantId, String outboundKey, String providerMessageId) {
      status = "sent";
      if (providerMessageId != null && !providerMessageId.isBlank()) {
        providerId = providerMessageId;
      }
    }

    @Override
    public void markFailed(TenantId tenantId, String outboundKey) {
      if (!"sent".equals(status)) {
        status = "failed";
      }
    }
  }
}
