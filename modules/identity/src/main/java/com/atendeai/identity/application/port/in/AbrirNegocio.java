package com.atendeai.identity.application.port.in;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface AbrirNegocio {

  Recibo abrir(String businessName, String email, String password);

  record Recibo(TenantId tenantId, UUID userId) {}
}
