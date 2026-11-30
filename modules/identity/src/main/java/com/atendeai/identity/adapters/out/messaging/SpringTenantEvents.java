package com.atendeai.identity.adapters.out.messaging;

import com.atendeai.identity.application.port.out.TenantEvents;
import com.atendeai.identity.domain.event.TenantRegistered;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class SpringTenantEvents implements TenantEvents {

  private final ApplicationEventPublisher publisher;

  public SpringTenantEvents(ApplicationEventPublisher publisher) {
    this.publisher = publisher;
  }

  @Override
  public void publish(TenantRegistered event) {
    publisher.publishEvent(event);
  }
}
