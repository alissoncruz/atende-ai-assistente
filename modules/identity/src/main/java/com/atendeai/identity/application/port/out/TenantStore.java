package com.atendeai.identity.application.port.out;

import com.atendeai.identity.domain.model.Tenant;

public interface TenantStore {

  void save(Tenant tenant);
}
