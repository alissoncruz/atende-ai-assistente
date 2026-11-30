package com.atendeai.whatsapp.application.port.out;

import com.atendeai.whatsapp.MessageReceived;

public interface WhatsAppEvents {

  void publish(MessageReceived event);
}
