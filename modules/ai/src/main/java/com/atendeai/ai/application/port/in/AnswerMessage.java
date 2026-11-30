package com.atendeai.ai.application.port.in;

import com.atendeai.whatsapp.MessageReceived;

public interface AnswerMessage {

  void answer(MessageReceived message);
}
