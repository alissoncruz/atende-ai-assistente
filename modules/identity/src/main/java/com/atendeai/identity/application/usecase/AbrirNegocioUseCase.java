package com.atendeai.identity.application.usecase;

import com.atendeai.identity.application.port.in.AbrirNegocio;
import com.atendeai.identity.application.port.out.PasswordHasher;
import com.atendeai.identity.application.port.out.TenantEvents;
import com.atendeai.identity.application.port.out.TenantSession;
import com.atendeai.identity.application.port.out.TenantStore;
import com.atendeai.identity.application.port.out.UserStore;
import com.atendeai.identity.domain.event.TenantRegistered;
import com.atendeai.identity.domain.model.AccountOwner;
import com.atendeai.identity.domain.model.EmailAddress;
import com.atendeai.identity.domain.model.Password;
import com.atendeai.identity.domain.model.PasswordHash;
import com.atendeai.identity.domain.model.Tenant;

public final class AbrirNegocioUseCase implements AbrirNegocio {

  private final TenantSession session;
  private final TenantStore tenants;
  private final UserStore users;
  private final TenantEvents events;
  private final PasswordHasher passwords;

  public AbrirNegocioUseCase(
      TenantSession session,
      TenantStore tenants,
      UserStore users,
      TenantEvents events,
      PasswordHasher passwords) {
    this.session = session;
    this.tenants = tenants;
    this.users = users;
    this.events = events;
    this.passwords = passwords;
  }

  @Override
  public Recibo abrir(String businessName, String email, String password) {
    String raw = Password.requireAcceptable(password);
    EmailAddress address = EmailAddress.parse(email);
    PasswordHash hash = PasswordHash.of(raw, passwords.hash(raw));
    Tenant tenant = Tenant.open(businessName);
    AccountOwner owner = AccountOwner.open(tenant.id(), address, hash);
    session.open(
        tenant.id(),
        () -> {
          tenants.save(tenant);
          users.save(owner);
          events.publish(TenantRegistered.of(tenant.id()));
        });
    return new Recibo(tenant.id(), owner.id());
  }
}
