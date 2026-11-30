package com.atendeai.ai.application.port.out;

import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.ReplyRequested;

public interface ChannelReplies {

  void reply(ReplyRequested event);

  void handoff(HandoffRequested event);
}
