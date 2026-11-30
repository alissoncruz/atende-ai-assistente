package com.atendeai.whatsapp.adapters.in.messaging;

import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.application.port.in.TransferToAttendant;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class HandoffRequestedListener {

  private final TransferToAttendant transfer;

  public HandoffRequestedListener(TransferToAttendant transfer) {
    this.transfer = transfer;
  }

  @ApplicationModuleListener
  public void onHandoffRequested(HandoffRequested event) {
    transfer.transfer(event);
  }
}
