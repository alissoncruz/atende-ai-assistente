package com.atendeai.whatsapp.adapters.in.messaging;

import com.atendeai.whatsapp.ReplyRequested;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class ReplyRequestedListener {

  @ApplicationModuleListener
  public void onReplyRequested(ReplyRequested event) {
    // O envio pela Graph API entra no incremento 4. O texto não é logado.
  }
}
