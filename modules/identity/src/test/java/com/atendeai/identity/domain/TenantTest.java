package com.atendeai.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.identity.domain.event.TenantRegistered;
import com.atendeai.identity.domain.model.Tenant;
import org.junit.jupiter.api.Test;

class TenantTest {

  @Test
  void opensWithTrimmedNameAndSameTenantId() {
    Tenant tenant = Tenant.open("  Padaria  ");

    assertThat(tenant.name()).isEqualTo("Padaria");
    assertThat(tenant.tenantId()).isEqualTo(tenant.id());
    assertThat(TenantRegistered.of(tenant.id()).tenantId()).isEqualTo(tenant.id().value());
  }

  @Test
  void rejectsBlankName() {
    assertThatThrownBy(() -> Tenant.open("   ")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> Tenant.open(null)).isInstanceOf(IllegalArgumentException.class);
  }
}
