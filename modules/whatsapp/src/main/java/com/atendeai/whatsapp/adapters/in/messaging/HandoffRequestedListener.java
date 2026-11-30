package com.atendeai.whatsapp.adapters.in.messaging;

import com.atendeai.whatsapp.HandoffRequested;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class HandoffRequestedListener {

  @ApplicationModuleListener
  public void onHandoffRequested(HandoffRequested event) {
    // O envio do aviso de handoff entra no incremento 4. O texto não é logado.
  }
}
