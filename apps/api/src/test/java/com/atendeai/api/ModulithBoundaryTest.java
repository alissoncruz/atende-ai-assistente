package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.atendeai.AtendeAiApplication;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulithBoundaryTest {

  private static final List<String> MODULES =
      List.of(
          "identity",
          "whatsapp",
          "ai",
          "crm",
          "scheduling",
          "followup",
          "analytics",
          "billing",
          "onboarding",
          "shared",
          "api");

  @Test
  void verifiesModuleBoundaries() {
    ApplicationModules modules = ApplicationModules.of(AtendeAiApplication.class);

    assertThat(modules.stream().map(module -> module.getName())).containsExactlyInAnyOrderElementsOf(MODULES);

    modules.verify();
  }
}
