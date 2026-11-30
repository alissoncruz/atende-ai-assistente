package com.atendeai.identity.configuration;

import com.atendeai.identity.adapters.out.security.BCryptPasswordHasher;
import com.atendeai.identity.adapters.out.security.HmacAccessTokens;
import com.atendeai.identity.application.port.in.AbrirNegocio;
import com.atendeai.identity.application.port.in.Entrar;
import com.atendeai.identity.application.port.in.RegisterTenant;
import com.atendeai.identity.application.port.out.PasswordHasher;
import com.atendeai.identity.application.port.out.TenantEvents;
import com.atendeai.identity.application.port.out.TenantSession;
import com.atendeai.identity.application.port.out.TenantStore;
import com.atendeai.identity.application.port.out.UserStore;
import com.atendeai.identity.application.usecase.AbrirNegocioUseCase;
import com.atendeai.identity.application.usecase.EntrarUseCase;
import com.atendeai.identity.application.usecase.RegisterTenantUseCase;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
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

  @Bean
  PasswordHasher passwordHasher() {
    return new BCryptPasswordHasher();
  }

  @Bean
  HmacAccessTokens accessTokens(
      @Value("${atendeai.jwt.secret}") String secret,
      @Value("${atendeai.jwt.ttl-minutes:60}") long ttlMinutes) {
    return new HmacAccessTokens(secret, Duration.ofMinutes(ttlMinutes));
  }

  @Bean
  AbrirNegocio abrirNegocio(
      TenantSession session,
      TenantStore tenants,
      UserStore users,
      TenantEvents events,
      PasswordHasher passwords) {
    return new AbrirNegocioUseCase(session, tenants, users, events, passwords);
  }

  @Bean
  Entrar entrar(UserStore users, PasswordHasher passwords, HmacAccessTokens tokens) {
    return new EntrarUseCase(users, passwords, tokens);
  }
}
