package com.atendeai.whatsapp.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.atendeai.whatsapp.domain.model.TranscriptWindow;
import java.util.List;
import org.junit.jupiter.api.Test;

class TranscriptWindowTest {

  @Test
  void keepsTheNewestLinesInsideTheBudget() {
    List<String> lines = List.of("cliente: um", "loja: dois", "cliente: tres", "cliente: quatro");

    assertThat(TranscriptWindow.clip(lines, 2, 100)).containsExactly("cliente: tres", "cliente: quatro");
    assertThat(TranscriptWindow.clip(lines, 10, "cliente: quatro".length())).containsExactly("cliente: quatro");
  }
}
