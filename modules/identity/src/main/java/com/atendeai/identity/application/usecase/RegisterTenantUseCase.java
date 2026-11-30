package com.atendeai.identity.application.usecase;

import com.atendeai.identity.application.port.in.RegisterTenant;
import com.atendeai.identity.application.port.out.TenantEvents;
import com.atendeai.identity.application.port.out.TenantSession;
import com.atendeai.identity.application.port.out.TenantStore;
import com.atendeai.identity.domain.event.TenantRegistered;
import com.atendeai.identity.domain.model.Tenant;
import com.atendeai.shared.TenantId;

public final class RegisterTenantUseCase implements RegisterTenant {

  private final TenantSession session;
  private final TenantStore store;
  private final TenantEvents events;

  public RegisterTenantUseCase(TenantSession session, TenantStore store, TenantEvents events) {
    this.session = session;
    this.store = store;
    this.events = events;
  }

  @Override
  public TenantId register(String name) {
    Tenant tenant = Tenant.open(name);
    session.open(
        tenant.id(),
        () -> {
          store.save(tenant);
          events.publish(TenantRegistered.of(tenant.id()));
        });
    return tenant.id();
  }
}
