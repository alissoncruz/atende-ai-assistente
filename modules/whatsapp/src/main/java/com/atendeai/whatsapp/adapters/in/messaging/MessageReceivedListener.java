package com.atendeai.whatsapp.adapters.in.messaging;

import com.atendeai.whatsapp.MessageReceived;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class MessageReceivedListener {

  @ApplicationModuleListener
  public void onMessageReceived(MessageReceived event) {
    // O registry conclui a publicação. O texto não é logado.
  }
}
