package com.atendeai.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.identity.application.port.in.Entrar;
import com.atendeai.identity.application.port.out.AccessTokenIssuer;
import com.atendeai.identity.application.port.out.PasswordHasher;
import com.atendeai.identity.application.port.out.UserStore;
import com.atendeai.identity.application.usecase.EntrarUseCase;
import com.atendeai.identity.domain.InvalidCredentials;
import com.atendeai.identity.domain.model.AccountOwner;
import com.atendeai.identity.domain.model.EmailAddress;
import com.atendeai.shared.TenantId;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EntrarUseCaseTest {

  @Test
  void returnsTokenWhenThePasswordMatches() {
    TenantId tenantId = TenantId.generate();
    UUID userId = UUID.randomUUID();
    Entrar useCase =
        new EntrarUseCase(
            new FixedUsers(Optional.of(new UserStore.StoredCredentials(userId, tenantId, "hash:senha-forte"))),
            new Hasher(),
            (id, tenant) -> new AccessTokenIssuer.IssuedAccessToken("token-" + id, 60));

    Entrar.Acesso access = useCase.entrar("dona@padaria.com", "senha-forte");

    assertThat(access.userId()).isEqualTo(userId);
    assertThat(access.tenantId()).isEqualTo(tenantId);
    assertThat(access.token()).isEqualTo("token-" + userId);
  }

  @Test
  void rejectsUnknownEmailOrWrongPassword() {
    Entrar useCase =
        new EntrarUseCase(
            new FixedUsers(Optional.empty()),
            new Hasher(),
            (id, tenant) -> new AccessTokenIssuer.IssuedAccessToken("token", 60));

    assertThatThrownBy(() -> useCase.entrar("dona@padaria.com", "senha-forte"))
        .isInstanceOf(InvalidCredentials.class);
    assertThatThrownBy(() -> useCase.entrar("nao-e-email", "senha-forte"))
        .isInstanceOf(InvalidCredentials.class);
  }

  private static final class FixedUsers implements UserStore {
    private final Optional<StoredCredentials> stored;

    private FixedUsers(Optional<StoredCredentials> stored) {
      this.stored = stored;
    }

    @Override
    public void save(AccountOwner owner) {}

    @Override
    public Optional<StoredCredentials> findByEmail(EmailAddress email) {
      return stored;
    }
  }

  private static final class Hasher implements PasswordHasher {
    @Override
    public String hash(String password) {
      return "hash:" + password;
    }

    @Override
    public boolean matches(String password, String hash) {
      return ("hash:" + password).equals(hash);
    }
  }
}
