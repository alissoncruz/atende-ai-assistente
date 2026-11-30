package com.atendeai.whatsapp.application.port.in;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface ReturnConversationToBot {

  void returnToBot(TenantId tenantId, UUID conversationId);
}
