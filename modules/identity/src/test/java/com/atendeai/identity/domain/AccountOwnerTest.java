package com.atendeai.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.identity.domain.model.AccountOwner;
import com.atendeai.identity.domain.model.EmailAddress;
import com.atendeai.identity.domain.model.Password;
import com.atendeai.identity.domain.model.PasswordHash;
import com.atendeai.shared.TenantId;
import org.junit.jupiter.api.Test;

class AccountOwnerTest {

  @Test
  void rejectsEmptyOrWeakPasswordAndKeepsHashDifferentFromIt() {
    assertThatThrownBy(() -> Password.requireAcceptable(null)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> Password.requireAcceptable("   ")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> Password.requireAcceptable("curta")).isInstanceOf(IllegalArgumentException.class);

    String raw = Password.requireAcceptable("senha-forte");
    assertThatThrownBy(() -> PasswordHash.of(raw, raw)).isInstanceOf(IllegalArgumentException.class);

    PasswordHash hash = PasswordHash.of(raw, "bcrypt:senha-forte");
    AccountOwner owner = AccountOwner.open(TenantId.generate(), EmailAddress.parse(" Dona@Padaria.com "), hash);

    assertThat(owner.email().value()).isEqualTo("dona@padaria.com");
    assertThat(owner.passwordHash().value()).isNotEqualTo(raw);
    assertThat(owner.role()).isEqualTo(AccountOwner.ROLE);
  }

  @Test
  void rejectsInvalidEmail() {
    assertThatThrownBy(() -> EmailAddress.parse("sem-arroba")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> EmailAddress.parse(null)).isInstanceOf(IllegalArgumentException.class);
  }
}
