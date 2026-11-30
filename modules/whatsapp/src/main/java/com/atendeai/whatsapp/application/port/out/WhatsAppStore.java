package com.atendeai.whatsapp.application.port.out;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.domain.model.Conversation;
import com.atendeai.whatsapp.domain.model.InboundText;
import com.atendeai.whatsapp.domain.model.StoredLine;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WhatsAppStore {

  Optional<Conversation> findConversation(TenantId tenantId, String customerWaId);

  void saveConversation(Conversation conversation);

  boolean insertMessage(TenantId tenantId, Conversation conversation, InboundText message);

  void noteCustomerMessage(TenantId tenantId, UUID conversationId);

  Optional<Conversation> findById(TenantId tenantId, UUID conversationId);

  void updateMode(Conversation conversation);

  List<Conversation> list(TenantId tenantId);

  List<StoredLine> history(TenantId tenantId, UUID conversationId);
}
