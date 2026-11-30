package com.atendeai.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TenantIdTest {

  @Test
  void rejectsNull() {
    assertThatThrownBy(() -> TenantId.of(null)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void keepsTheGivenValue() {
    UUID value = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

    TenantId tenantId = TenantId.of(value);

    assertThat(tenantId.value()).isEqualTo(value);
    assertThat(tenantId).isEqualTo(TenantId.of(value));
  }
}
