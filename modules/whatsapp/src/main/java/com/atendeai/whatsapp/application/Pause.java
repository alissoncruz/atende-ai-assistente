package com.atendeai.whatsapp.application;

import java.time.Duration;

@FunctionalInterface
public interface Pause {

  void await(Duration duration);
}
