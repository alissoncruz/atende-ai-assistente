package com.atendeai.ai.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.ai.domain.model.FaqPrompt;
import com.atendeai.ai.domain.model.FaqWindow;
import com.atendeai.ai.domain.model.ReplyDecision;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReplyDecisionTest {

  @Test
  void humanRequestDoesNotNeedTheModel() {
    assertThat(ReplyDecision.asksForHuman("quero um atendente")).isTrue();
    assertThat(ReplyDecision.handoff().kind()).isEqualTo(ReplyDecision.Kind.HANDOFF);
  }

  @Test
  void unknownAndFailureBecomeFallback() {
    ReplyDecision unknown = ReplyDecision.fromModel(false, "", "Tente de novo.");
    ReplyDecision blank = ReplyDecision.fromModel(true, "  ", "Tente de novo.");

    assertThat(unknown.kind()).isEqualTo(ReplyDecision.Kind.FALLBACK);
    assertThat(unknown.text()).isEqualTo("Tente de novo.");
    assertThat(blank.text()).isEqualTo("Tente de novo.");
    assertThat(ReplyDecision.fromModel(false, null, " ").text()).isEqualTo(ReplyDecision.DEFAULT_FALLBACK);
  }

  @Test
  void knownAnswerIsKept() {
    ReplyDecision decision = ReplyDecision.fromModel(true, "  das 9 as 18  ", "fallback");

    assertThat(decision.kind()).isEqualTo(ReplyDecision.Kind.ANSWER);
    assertThat(decision.text()).isEqualTo("das 9 as 18");
  }

  @Test
  void faqWindowStopsAtTheLimit() {
    List<FaqEntry> entries =
        List.of(new FaqEntry("horario", "9-18"), new FaqEntry("endereco", "centro"), new FaqEntry("extra", "fora"));

    List<FaqEntry> fitted = FaqWindow.fit(entries, 2, 100);

    assertThat(fitted).hasSize(2);
    assertThat(FaqWindow.fit(entries, 20, 5)).isEmpty();
    assertThat(FaqPrompt.instructions(entries, 1, 100)).contains("horario").doesNotContain("endereco");
  }
}
