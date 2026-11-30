package com.atendeai.identity.application.port.in;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface Entrar {

  Acesso entrar(String email, String password);

  record Acesso(UUID userId, TenantId tenantId, String token, long expiresInSeconds) {}
}
