package com.atendeai.identity.configuration;

import com.atendeai.identity.application.port.in.RegisterTenant;
import com.atendeai.identity.application.port.out.TenantEvents;
import com.atendeai.identity.application.port.out.TenantSession;
import com.atendeai.identity.application.port.out.TenantStore;
import com.atendeai.identity.application.usecase.RegisterTenantUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
public class IdentityConfiguration {

  @Bean
  RegisterTenant registerTenant(TenantSession session, TenantStore store, TenantEvents events) {
    return new RegisterTenantUseCase(session, store, events);
  }
}
