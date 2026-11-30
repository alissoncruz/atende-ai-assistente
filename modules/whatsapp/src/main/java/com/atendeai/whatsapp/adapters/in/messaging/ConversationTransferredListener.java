package com.atendeai.whatsapp.adapters.in.messaging;

import com.atendeai.whatsapp.ConversationTransferred;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class ConversationTransferredListener {

  @ApplicationModuleListener
  public void onConversationTransferred(ConversationTransferred event) {
    // O estado da conversa já foi gravado. Este listener só conclui o outbox.
  }
}
