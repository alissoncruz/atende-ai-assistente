package com.atendeai.identity.application.usecase;

import com.atendeai.identity.application.port.in.Entrar;
import com.atendeai.identity.application.port.out.AccessTokenIssuer;
import com.atendeai.identity.application.port.out.PasswordHasher;
import com.atendeai.identity.application.port.out.UserStore;
import com.atendeai.identity.application.port.out.UserStore.StoredCredentials;
import com.atendeai.identity.domain.InvalidCredentials;
import com.atendeai.identity.domain.model.EmailAddress;

public final class EntrarUseCase implements Entrar {

  private final UserStore users;
  private final PasswordHasher passwords;
  private final AccessTokenIssuer tokens;

  public EntrarUseCase(UserStore users, PasswordHasher passwords, AccessTokenIssuer tokens) {
    this.users = users;
    this.passwords = passwords;
    this.tokens = tokens;
  }

  @Override
  public Acesso entrar(String email, String password) {
    EmailAddress address = parse(email);
    if (password == null || password.isBlank()) {
      throw new InvalidCredentials();
    }
    StoredCredentials stored =
        users.findByEmail(address).orElseThrow(InvalidCredentials::new);
    if (!passwords.matches(password, stored.passwordHash())) {
      throw new InvalidCredentials();
    }
    AccessTokenIssuer.IssuedAccessToken issued = tokens.issue(stored.id(), stored.tenantId());
    return new Acesso(stored.id(), stored.tenantId(), issued.value(), issued.expiresInSeconds());
  }

  private static EmailAddress parse(String email) {
    try {
      return EmailAddress.parse(email);
    } catch (IllegalArgumentException exception) {
      throw new InvalidCredentials();
    }
  }
}
