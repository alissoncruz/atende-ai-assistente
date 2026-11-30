package com.atendeai.identity.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.atendeai.identity.application.port.out.TenantEvents;
import com.atendeai.identity.application.port.out.TenantSession;
import com.atendeai.identity.application.port.out.TenantStore;
import com.atendeai.identity.application.usecase.RegisterTenantUseCase;
import com.atendeai.identity.domain.event.TenantRegistered;
import com.atendeai.identity.domain.model.Tenant;
import com.atendeai.shared.TenantId;
import org.junit.jupiter.api.Test;

class RegisterTenantUseCaseTest {

  @Test
  void savesAndPublishesInsideTheTenantSession() {
    RecordingSession session = new RecordingSession();
    RecordingStore store = new RecordingStore();
    RecordingEvents events = new RecordingEvents();
    RegisterTenantUseCase useCase = new RegisterTenantUseCase(session, store, events);

    TenantId id = useCase.register("  Padaria  ");

    assertThat(store.saved.name()).isEqualTo("Padaria");
    assertThat(store.saved.id()).isEqualTo(id);
    assertThat(session.tenantId).isEqualTo(id);
    assertThat(session.ran).isTrue();
    assertThat(events.published.tenantId()).isEqualTo(id.value());
  }

  private static final class RecordingSession implements TenantSession {
    private TenantId tenantId;
    private boolean ran;

    @Override
    public void open(TenantId tenantId, Runnable work) {
      this.tenantId = tenantId;
      work.run();
      this.ran = true;
    }
  }

  private static final class RecordingStore implements TenantStore {
    private Tenant saved;

    @Override
    public void save(Tenant tenant) {
      this.saved = tenant;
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
