package com.atendeai.whatsapp.application.port.in;

import com.atendeai.whatsapp.HandoffRequested;

public interface TransferToAttendant {

  void transfer(HandoffRequested handoff);
}
