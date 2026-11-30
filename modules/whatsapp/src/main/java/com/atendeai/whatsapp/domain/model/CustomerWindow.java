package com.atendeai.whatsapp.domain.model;

import java.time.Duration;
import java.time.Instant;

public final class CustomerWindow {

  public static final Duration LENGTH = Duration.ofHours(24);

  private CustomerWindow() {}

  public static boolean open(Instant lastCustomerMessage, Instant now) {
    if (lastCustomerMessage == null || now == null) {
      return false;
    }
    return lastCustomerMessage.isAfter(now.minus(LENGTH));
  }
}
