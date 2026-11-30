package com.atendeai.ai.application.usecase;

import com.atendeai.ai.application.port.in.AnswerMessage;
import com.atendeai.ai.application.port.out.ChannelReplies;
import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.application.port.out.LanguageModel;
import com.atendeai.ai.application.port.out.ModelAnswer;
import com.atendeai.ai.application.port.out.ModelPrompt;
import com.atendeai.ai.application.port.out.TenantSession;
import com.atendeai.ai.domain.model.FaqPrompt;
import com.atendeai.ai.domain.model.ReplyDecision;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.MessageReceived;
import com.atendeai.whatsapp.ReplyRequested;

public final class AnswerMessageUseCase implements AnswerMessage {

  private final TenantSession session;
  private final FaqCatalog faqs;
  private final LanguageModel model;
  private final ChannelReplies replies;
  private final int maxEntries;
  private final int maxCharacters;

  public AnswerMessageUseCase(
      TenantSession session,
      FaqCatalog faqs,
      LanguageModel model,
      ChannelReplies replies,
      int maxEntries,
      int maxCharacters) {
    this.session = session;
    this.faqs = faqs;
    this.model = model;
    this.replies = replies;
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
    ModelAnswer modelAnswer;
    try {
      modelAnswer = model.answer(new ModelPrompt(instructions, message.text()));
    } catch (RuntimeException exception) {
      modelAnswer = ModelAnswer.unknown();
    }
    ReplyDecision decision = ReplyDecision.fromModel(modelAnswer.known(), modelAnswer.text(), faqs.fallbackText(tenantId));
    replies.reply(new ReplyRequested(message.tenantId(), message.conversationId(), decision.text()));
  }
}
