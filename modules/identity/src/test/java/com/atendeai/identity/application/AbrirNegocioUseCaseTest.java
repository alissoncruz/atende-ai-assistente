package com.atendeai.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.identity.application.port.in.AbrirNegocio;
import com.atendeai.identity.application.port.out.PasswordHasher;
import com.atendeai.identity.application.port.out.TenantEvents;
import com.atendeai.identity.application.port.out.TenantSession;
import com.atendeai.identity.application.port.out.TenantStore;
import com.atendeai.identity.application.port.out.UserStore;
import com.atendeai.identity.application.usecase.AbrirNegocioUseCase;
import com.atendeai.identity.domain.EmailAlreadyUsed;
import com.atendeai.identity.domain.event.TenantRegistered;
import com.atendeai.identity.domain.model.AccountOwner;
import com.atendeai.identity.domain.model.EmailAddress;
import com.atendeai.identity.domain.model.Tenant;
import com.atendeai.shared.TenantId;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AbrirNegocioUseCaseTest {

  @Test
  void createsTenantAndOwnerWithoutStoringThePassword() {
    RecordingSession session = new RecordingSession();
    RecordingTenants tenants = new RecordingTenants();
    RecordingUsers users = new RecordingUsers();
    RecordingEvents events = new RecordingEvents();
    AbrirNegocio useCase =
        new AbrirNegocioUseCase(session, tenants, users, events, new PrefixHasher());

    AbrirNegocio.Recibo receipt = useCase.abrir("  Padaria  ", "Dona@Padaria.com", "senha-forte");

    assertThat(tenants.saved.name()).isEqualTo("Padaria");
    assertThat(users.saved.email().value()).isEqualTo("dona@padaria.com");
    assertThat(users.saved.passwordHash().value()).isEqualTo("hash:senha-forte").isNotEqualTo("senha-forte");
    assertThat(receipt.tenantId()).isEqualTo(session.tenantId);
    assertThat(events.published.tenantId()).isEqualTo(receipt.tenantId().value());
  }

  @Test
  void rejectsDuplicateEmailBeforePublishing() {
    RecordingUsers users = new RecordingUsers();
    users.failOnSave = true;
    RecordingEvents events = new RecordingEvents();
    AbrirNegocio useCase =
        new AbrirNegocioUseCase(new RecordingSession(), new RecordingTenants(), users, events, new PrefixHasher());

    assertThatThrownBy(() -> useCase.abrir("Outra", "dona@padaria.com", "senha-forte"))
        .isInstanceOf(EmailAlreadyUsed.class);
    assertThat(events.published).isNull();
  }

  @Test
  void rejectsWeakPassword() {
    AbrirNegocio useCase =
        new AbrirNegocioUseCase(
            new RecordingSession(), new RecordingTenants(), new RecordingUsers(), new RecordingEvents(), new PrefixHasher());

    assertThatThrownBy(() -> useCase.abrir("Padaria", "dona@padaria.com", "curta"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static final class PrefixHasher implements PasswordHasher {
    @Override
    public String hash(String password) {
      return "hash:" + password;
    }

    @Override
    public boolean matches(String password, String hash) {
      return hash.equals("hash:" + password);
    }
  }

  private static final class RecordingSession implements TenantSession {
    private TenantId tenantId;

    @Override
    public void open(TenantId tenantId, Runnable work) {
      this.tenantId = tenantId;
      work.run();
    }
  }

  private static final class RecordingTenants implements TenantStore {
    private Tenant saved;

    @Override
    public void save(Tenant tenant) {
      this.saved = tenant;
    }
  }

  private static final class RecordingUsers implements UserStore {
    private AccountOwner saved;
    private boolean failOnSave;

    @Override
    public void save(AccountOwner owner) {
      if (failOnSave) {
        throw new EmailAlreadyUsed();
      }
      this.saved = owner;
    }

    @Override
    public Optional<StoredCredentials> findByEmail(EmailAddress email) {
      return Optional.empty();
    }
  }

  private static final class RecordingEvents implements TenantEvents {
    private TenantRegistered published;

    @Override
    public void publish(TenantRegistered event) {
      this.published = event;
    }
  }
}
