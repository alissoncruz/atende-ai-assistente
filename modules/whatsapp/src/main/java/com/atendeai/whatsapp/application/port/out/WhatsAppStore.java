package com.atendeai.whatsapp.application.port.out;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.domain.model.Conversation;
import com.atendeai.whatsapp.domain.model.InboundText;
import java.util.Optional;

public interface WhatsAppStore {

  Optional<Conversation> findConversation(TenantId tenantId, String customerWaId);

  void saveConversation(Conversation conversation);

  boolean insertMessage(TenantId tenantId, Conversation conversation, InboundText message);
}
