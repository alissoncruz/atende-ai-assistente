package com.atendeai.whatsapp.application.port.in;

import com.atendeai.whatsapp.ReplyRequested;

public interface SendReply {

  void send(ReplyRequested reply);
}
