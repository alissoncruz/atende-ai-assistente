package com.atendeai.whatsapp.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.DeliveryMetrics;
import com.atendeai.whatsapp.MessageReceived;
import com.atendeai.whatsapp.application.port.in.ReceiveOutcome;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppEvents;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.application.usecase.ReceiveWhatsAppMessageUseCase;
import com.atendeai.whatsapp.domain.model.AttendanceMode;
import com.atendeai.whatsapp.domain.model.Conversation;
import com.atendeai.whatsapp.domain.model.InboundNotice;
import com.atendeai.whatsapp.domain.model.InboundText;
import com.atendeai.whatsapp.domain.model.StoredLine;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReceiveWhatsAppMessageUseCaseTest {

  private final TenantId tenantId = TenantId.generate();
  private final RecordingChannels channels = new RecordingChannels();
  private final RecordingStore store = new RecordingStore();
  private final RecordingEvents events = new RecordingEvents();
  private final ReceiveWhatsAppMessageUseCase useCase =
      new ReceiveWhatsAppMessageUseCase(channels, new ImmediateSession(), store, events, new NoMetrics());

  @Test
  void unknownChannelDoesNotStore() {
    channels.known = false;

    ReceiveOutcome outcome = useCase.receive(notice("wamid.1", "oi"));

    assertThat(outcome).isEqualTo(ReceiveOutcome.UNKNOWN_CHANNEL);
    assertThat(store.messages).isEmpty();
    assertThat(events.published).isEmpty();
  }

  @Test
  void publishesOnceForABotConversation() {
    ReceiveOutcome first = useCase.receive(notice("wamid.1", "oi"));
    ReceiveOutcome second = useCase.receive(notice("wamid.1", "oi"));

    assertThat(first).isEqualTo(ReceiveOutcome.PUBLISHED);
    assertThat(second).isEqualTo(ReceiveOutcome.DUPLICATE);
    assertThat(events.published).hasSize(1);
    assertThat(events.published.getFirst().tenantId()).isEqualTo(tenantId.value());
    assertThat(events.published.getFirst().text()).isEqualTo("oi");
  }

  @Test
  void humanConversationStoresWithoutPublishing() {
    store.conversation =
        Conversation.restore(UUID.randomUUID(), tenantId, "5511999999999", AttendanceMode.HUMAN);

    ReceiveOutcome outcome = useCase.receive(notice("wamid.2", "quero humano"));

    assertThat(outcome).isEqualTo(ReceiveOutcome.STORED);
    assertThat(store.messages).contains("wamid.2");
    assertThat(events.published).isEmpty();
  }

  private InboundNotice notice(String id, String text) {
    return new InboundNotice("PHONE", new InboundText(id, "5511999999999", text));
  }

  private final class RecordingChannels implements ChannelDirectory {
    private boolean known = true;

    @Override
    public Optional<TenantId> tenantOf(String phoneNumberId) {
      return known ? Optional.of(tenantId) : Optional.empty();
    }

    @Override
    public Optional<String> phoneNumberIdOf(TenantId tenantId) {
      return Optional.of("PHONE");
    }
  }

  private static final class NoMetrics implements DeliveryMetrics {
    @Override
    public void received(java.util.UUID tenantId) {}

    @Override
    public void sent(java.util.UUID tenantId) {}

    @Override
    public void sendFailed(java.util.UUID tenantId) {}

    @Override
    public void handoff(java.util.UUID tenantId) {}
  }

  private static final class ImmediateSession implements TenantSession {
    @Override
    public void open(TenantId tenantId, Runnable work) {
      work.run();
    }
  }

  private static final class RecordingStore implements WhatsAppStore {
    private Conversation conversation;
    private final Set<String> messages = new HashSet<>();

    @Override
    public Optional<Conversation> findConversation(TenantId tenantId, String customerWaId) {
      return Optional.ofNullable(conversation);
    }

    @Override
    public void saveConversation(Conversation conversation) {
      this.conversation = conversation;
    }

    @Override
    public boolean insertMessage(TenantId tenantId, Conversation conversation, InboundText message) {
      return messages.add(message.metaMessageId());
    }

    @Override
    public void noteCustomerMessage(TenantId tenantId, UUID conversationId) {}

    @Override
    public Optional<Conversation> findById(TenantId tenantId, java.util.UUID conversationId) {
      return Optional.ofNullable(conversation).filter(item -> item.id().equals(conversationId));
    }

    @Override
    public void updateMode(Conversation conversation) {
      this.conversation = conversation;
    }

    @Override
    public java.util.List<Conversation> list(TenantId tenantId) {
      return conversation == null ? java.util.List.of() : java.util.List.of(conversation);
    }

    @Override
    public java.util.List<StoredLine> history(TenantId tenantId, UUID conversationId) {
      return java.util.List.of();
    }
  }

  private static final class RecordingEvents implements WhatsAppEvents {
    private final List<MessageReceived> published = new ArrayList<>();

    @Override
    public void publish(MessageReceived event) {
      published.add(event);
    }

    @Override
    public void publishTransferred(com.atendeai.whatsapp.ConversationTransferred event) {}
  }
}
