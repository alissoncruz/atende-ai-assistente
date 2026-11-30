package com.atendeai.identity.application.port.out;

import com.atendeai.identity.domain.model.AccountOwner;
import com.atendeai.identity.domain.model.EmailAddress;
import com.atendeai.shared.TenantId;
import java.util.Optional;
import java.util.UUID;

public interface UserStore {

  void save(AccountOwner owner);

  Optional<StoredCredentials> findByEmail(EmailAddress email);

  record StoredCredentials(UUID id, TenantId tenantId, String passwordHash) {}
}
