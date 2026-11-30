package com.atendeai.ai.adapters.in.messaging;

import com.atendeai.ai.application.port.in.AnswerMessage;
import com.atendeai.whatsapp.MessageReceived;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class MessageReceivedListener {

  private final AnswerMessage answerMessage;

  public MessageReceivedListener(AnswerMessage answerMessage) {
    this.answerMessage = answerMessage;
  }

  @ApplicationModuleListener
  public void onMessageReceived(MessageReceived event) {
    answerMessage.answer(event);
  }
}
