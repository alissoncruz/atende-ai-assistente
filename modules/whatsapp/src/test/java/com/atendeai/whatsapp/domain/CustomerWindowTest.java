package com.atendeai.whatsapp.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.atendeai.whatsapp.domain.model.CustomerWindow;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CustomerWindowTest {

  @Test
  void staysOpenInsideTwentyFourHoursAndClosesAtTheBoundary() {
    Instant now = Instant.parse("2026-11-30T12:00:00Z");

    assertThat(CustomerWindow.open(now.minus(CustomerWindow.LENGTH).plusSeconds(1), now)).isTrue();
    assertThat(CustomerWindow.open(now.minus(CustomerWindow.LENGTH), now)).isFalse();
    assertThat(CustomerWindow.open(null, now)).isFalse();
  }
}
