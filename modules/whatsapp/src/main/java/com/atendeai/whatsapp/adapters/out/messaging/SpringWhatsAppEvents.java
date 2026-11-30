package com.atendeai.whatsapp.adapters.out.messaging;

import com.atendeai.whatsapp.ConversationTransferred;
import com.atendeai.whatsapp.MessageReceived;
import com.atendeai.whatsapp.application.port.out.WhatsAppEvents;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class SpringWhatsAppEvents implements WhatsAppEvents {

  private final ApplicationEventPublisher publisher;

  public SpringWhatsAppEvents(ApplicationEventPublisher publisher) {
    this.publisher = publisher;
  }

  @Override
  public void publish(MessageReceived event) {
    publisher.publishEvent(event);
  }

  @Override
  public void publishTransferred(ConversationTransferred event) {
    publisher.publishEvent(event);
  }
}
