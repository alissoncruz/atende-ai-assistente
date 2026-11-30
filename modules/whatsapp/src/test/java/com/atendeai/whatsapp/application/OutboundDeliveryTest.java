package com.atendeai.whatsapp.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.DeliveryMetrics;
import com.atendeai.whatsapp.application.SendRejected;
import com.atendeai.whatsapp.application.port.out.CustomerCareWindow;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.OutboundLedger.Claim;
import com.atendeai.whatsapp.application.port.out.WhatsAppSender;
import com.atendeai.whatsapp.application.usecase.OutboundDelivery;
import com.atendeai.whatsapp.domain.model.Conversation;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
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
    OutboundDelivery delivery = delivery(ledger, sender, true, new ArrayList<>());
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
            throw new SendRejected(true);
          }
          return "wamid.2";
        };
    List<Duration> waits = new ArrayList<>();
    OutboundDelivery delivery = delivery(ledger, sender, true, waits);
    Conversation conversation = Conversation.start(TenantId.generate(), "5511900002222");

    assertThat(delivery.deliver(conversation.tenantId(), conversation, "phone", "reply", "oi")).isTrue();
    assertThat(calls.get()).isEqualTo(2);
    assertThat(waits).containsExactly(Duration.ofSeconds(1));
    assertThat(ledger.status).isEqualTo("sent");
  }

  @Test
  void closedWindowFailsOnceWithoutCallingTheNetwork() {
    MemoryLedger ledger = new MemoryLedger();
    AtomicInteger calls = new AtomicInteger();
    WhatsAppSender sender =
        (phoneNumberId, customerWaId, text) -> {
          calls.incrementAndGet();
          return "wamid.3";
        };
    Conversation conversation = Conversation.start(TenantId.generate(), "5511900003333");

    assertThatThrownBy(
            () -> delivery(ledger, sender, false, new ArrayList<>()).deliver(conversation.tenantId(), conversation, "phone", "reply", "oi"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("fora_da_janela");
    assertThat(calls.get()).isZero();
  }

  @Test
  void terminalRejectionDoesNotWait() {
    MemoryLedger ledger = new MemoryLedger();
    AtomicInteger calls = new AtomicInteger();
    List<Duration> waits = new ArrayList<>();
    WhatsAppSender sender =
        (phoneNumberId, customerWaId, text) -> {
          calls.incrementAndGet();
          throw new SendRejected(false);
        };
    Conversation conversation = Conversation.start(TenantId.generate(), "5511900004444");

    assertThatThrownBy(
            () -> delivery(ledger, sender, true, waits).deliver(conversation.tenantId(), conversation, "phone", "reply", "oi"))
        .isInstanceOf(IllegalStateException.class);
    assertThat(calls.get()).isEqualTo(1);
    assertThat(waits).isEmpty();
  }

  private static OutboundDelivery delivery(
      MemoryLedger ledger, WhatsAppSender sender, boolean open, List<Duration> waits) {
    CustomerCareWindow window = (tenantId, conversationId) -> open;
    DeliveryMetrics metrics =
        new DeliveryMetrics() {
          @Override
          public void received(UUID tenantId) {}

          @Override
          public void sent(UUID tenantId) {}

          @Override
          public void sendFailed(UUID tenantId) {}

          @Override
          public void handoff(UUID tenantId) {}
        };
    return new OutboundDelivery(ledger, sender, window, waits::add, metrics);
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
