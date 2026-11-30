package com.atendeai.ai.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.atendeai.ai.application.port.out.ChannelReplies;
import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.application.port.out.LanguageModel;
import com.atendeai.ai.application.port.out.ModelAnswer;
import com.atendeai.ai.application.port.out.ModelPrompt;
import com.atendeai.ai.application.port.out.TenantSession;
import com.atendeai.ai.application.usecase.AnswerMessageUseCase;
import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.ai.domain.model.ReplyDecision;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.MessageReceived;
import com.atendeai.whatsapp.RecentTranscript;
import com.atendeai.whatsapp.ReplyRequested;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AnswerMessageUseCaseTest {

  private final TenantId tenantId = TenantId.generate();
  private final UUID conversationId = UUID.randomUUID();
  private final RecordingModel model = new RecordingModel();
  private final RecordingReplies replies = new RecordingReplies();
  private final AnswerMessageUseCase useCase =
      new AnswerMessageUseCase(
          new ImmediateSession(),
          new StaticFaqs(),
          model,
          replies,
          new FixedTranscript(),
          (tenantId, nanos) -> {},
          20,
          4000);

  @Test
  void handoffDoesNotCallTheModel() {
    useCase.answer(message("quero atendente"));

    assertThat(model.called).isFalse();
    assertThat(replies.handoff.text()).isEqualTo(ReplyDecision.HANDOFF_TEXT);
    assertThat(replies.reply).isNull();
  }

  @Test
  void failureBecomesFallback() {
    model.fail = true;

    useCase.answer(message("qual o preco"));

    assertThat(replies.reply.text()).isEqualTo("Tente de novo.");
    assertThat(replies.handoff).isNull();
  }

  @Test
  void unknownBecomesFallbackAndKnownAnswerIsPublished() {
    model.known = false;
    useCase.answer(message("algo"));
    assertThat(replies.reply.text()).isEqualTo("Tente de novo.");

    replies.reply = null;
    model.known = true;
    model.answer = "das 9 as 18";
    useCase.answer(message("horario"));
    assertThat(replies.reply.text()).isEqualTo("das 9 as 18");
    assertThat(model.lastInstructions).contains("horario");
    assertThat(model.lastUserText).contains("cliente: horario");
  }

  private MessageReceived message(String text) {
    return new MessageReceived(tenantId.value(), conversationId, "wamid." + text.hashCode(), text);
  }

  private static final class ImmediateSession implements TenantSession {
    @Override
    public void open(TenantId tenantId, Runnable work) {
      work.run();
    }
  }

  private final class StaticFaqs implements FaqCatalog {
    @Override
    public List<FaqEntry> list(TenantId tenantId) {
      return List.of(new FaqEntry("horario", "9-18"));
    }

    @Override
    public String fallbackText(TenantId tenantId) {
      return "Tente de novo.";
    }
  }

  private static final class RecordingModel implements LanguageModel {
    private boolean called;
    private boolean fail;
    private boolean known = true;
    private String answer = "ok";
    private String lastInstructions;
    private String lastUserText;

    @Override
    public ModelAnswer answer(ModelPrompt prompt) {
      called = true;
      lastInstructions = prompt.instructions();
      lastUserText = prompt.userText();
      if (fail) {
        throw new IllegalStateException("modelo indisponivel");
      }
      return known ? ModelAnswer.known(answer) : ModelAnswer.unknown();
    }
  }

  private final class FixedTranscript implements RecentTranscript {
    @Override
    public List<String> latest(UUID tenantId, UUID conversationId, int maxMessages, int maxCharacters) {
      return List.of("cliente: " + "horario");
    }
  }

  private static final class RecordingReplies implements ChannelReplies {
    private ReplyRequested reply;
    private HandoffRequested handoff;

    @Override
    public void reply(ReplyRequested event) {
      this.reply = event;
    }

    @Override
    public void handoff(HandoffRequested event) {
      this.handoff = event;
    }
  }
}
