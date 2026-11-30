package com.atendeai.ai.application.usecase;

import com.atendeai.ai.application.port.in.AnswerMessage;
import com.atendeai.ai.application.port.out.ChannelReplies;
import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.application.port.out.LanguageModel;
import com.atendeai.ai.application.port.out.ModelAnswer;
import com.atendeai.ai.application.port.out.ModelPrompt;
import com.atendeai.ai.application.port.out.TenantSession;
import com.atendeai.ai.ModelMetrics;
import com.atendeai.ai.domain.model.FaqPrompt;
import com.atendeai.ai.domain.model.ReplyDecision;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.MessageReceived;
import com.atendeai.whatsapp.RecentTranscript;
import com.atendeai.whatsapp.ReplyRequested;
import java.util.List;

public final class AnswerMessageUseCase implements AnswerMessage {

  private final TenantSession session;
  private final FaqCatalog faqs;
  private final LanguageModel model;
  private final ChannelReplies replies;
  private final RecentTranscript transcript;
  private final ModelMetrics metrics;
  private final int maxEntries;
  private final int maxCharacters;

  public AnswerMessageUseCase(
      TenantSession session,
      FaqCatalog faqs,
      LanguageModel model,
      ChannelReplies replies,
      RecentTranscript transcript,
      ModelMetrics metrics,
      int maxEntries,
      int maxCharacters) {
    this.session = session;
    this.faqs = faqs;
    this.model = model;
    this.replies = replies;
    this.transcript = transcript;
    this.metrics = metrics;
    this.maxEntries = maxEntries;
    this.maxCharacters = maxCharacters;
  }

  @Override
  public void answer(MessageReceived message) {
    TenantId tenantId = TenantId.of(message.tenantId());
    if (ReplyDecision.asksForHuman(message.text())) {
      session.open(
          tenantId,
          () ->
              replies.handoff(
                  new HandoffRequested(
                      message.tenantId(), message.conversationId(), ReplyDecision.HANDOFF_TEXT)));
      return;
    }
    session.open(tenantId, () -> replyFromModel(tenantId, message));
  }

  private void replyFromModel(TenantId tenantId, MessageReceived message) {
    String instructions = FaqPrompt.instructions(faqs.list(tenantId), maxEntries, maxCharacters);
    List<String> history =
        transcript.latest(message.tenantId(), message.conversationId(), 10, maxCharacters);
    String userText = history.isEmpty() ? message.text() : String.join("\n", history);
    ModelAnswer modelAnswer;
    long started = System.nanoTime();
    try {
      modelAnswer = model.answer(new ModelPrompt(instructions, userText));
    } catch (RuntimeException exception) {
      modelAnswer = ModelAnswer.unknown();
    } finally {
      metrics.record(message.tenantId(), System.nanoTime() - started);
    }
    ReplyDecision decision = ReplyDecision.fromModel(modelAnswer.known(), modelAnswer.text(), faqs.fallbackText(tenantId));
    replies.reply(new ReplyRequested(message.tenantId(), message.conversationId(), decision.text()));
  }
}
