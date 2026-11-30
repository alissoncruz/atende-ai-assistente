package com.atendeai.whatsapp.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.domain.model.AttendanceMode;
import com.atendeai.whatsapp.domain.model.Conversation;
import com.atendeai.whatsapp.domain.model.InboundText;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConversationTest {

  @Test
  void botConversationNotifiesTheBot() {
    Conversation conversation = Conversation.start(TenantId.generate(), "5511999999999");

    assertThat(conversation.notifiesBot()).isTrue();
    assertThat(conversation.mode()).isEqualTo(AttendanceMode.BOT);
  }

  @Test
  void humanConversationDoesNotNotifyTheBot() {
    TenantId tenantId = TenantId.generate();
    Conversation conversation =
        Conversation.restore(UUID.randomUUID(), tenantId, "5511888888888", AttendanceMode.HUMAN);

    assertThat(conversation.notifiesBot()).isFalse();
    assertThat(conversation.tenantId()).isEqualTo(tenantId);
  }

  @Test
  void rejectsIncompleteMessage() {
    assertThatThrownBy(() -> new InboundText("  ", "5511", "oi"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new InboundText("wamid.1", "5511", "  "))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
