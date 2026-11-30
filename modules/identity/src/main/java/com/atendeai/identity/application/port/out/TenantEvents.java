package com.atendeai.identity.application.port.out;

import com.atendeai.identity.domain.event.TenantRegistered;

public interface TenantEvents {

  void publish(TenantRegistered event);
}
