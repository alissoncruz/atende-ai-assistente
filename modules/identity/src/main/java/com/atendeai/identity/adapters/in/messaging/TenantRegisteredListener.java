package com.atendeai.identity.adapters.in.messaging;

import com.atendeai.identity.domain.event.TenantRegistered;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class TenantRegisteredListener {

  @ApplicationModuleListener
  public void onTenantRegistered(TenantRegistered event) {
    // O registry JDBC conclui a publicação depois do commit. O payload não é logado.
  }
}
