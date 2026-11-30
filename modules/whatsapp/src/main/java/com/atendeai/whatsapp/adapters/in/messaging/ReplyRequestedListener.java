package com.atendeai.whatsapp.adapters.in.messaging;

import com.atendeai.whatsapp.ReplyRequested;
import com.atendeai.whatsapp.application.port.in.SendReply;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class ReplyRequestedListener {

  private final SendReply sendReply;

  public ReplyRequestedListener(SendReply sendReply) {
    this.sendReply = sendReply;
  }

  @ApplicationModuleListener
  public void onReplyRequested(ReplyRequested event) {
    sendReply.send(event);
  }
}
