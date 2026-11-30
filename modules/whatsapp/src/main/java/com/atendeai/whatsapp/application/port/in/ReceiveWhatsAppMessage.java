package com.atendeai.whatsapp.application.port.in;

import com.atendeai.whatsapp.domain.model.InboundNotice;

public interface ReceiveWhatsAppMessage {

  ReceiveOutcome receive(InboundNotice notice);
}
