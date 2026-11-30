package com.atendeai.ai.adapters.out.messaging;

import com.atendeai.ai.application.port.out.ChannelReplies;
import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.ReplyRequested;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class SpringChannelReplies implements ChannelReplies {

  private final ApplicationEventPublisher publisher;

  public SpringChannelReplies(ApplicationEventPublisher publisher) {
    this.publisher = publisher;
  }

  @Override
  public void reply(ReplyRequested event) {
    publisher.publishEvent(event);
  }

  @Override
  public void handoff(HandoffRequested event) {
    publisher.publishEvent(event);
  }
}
