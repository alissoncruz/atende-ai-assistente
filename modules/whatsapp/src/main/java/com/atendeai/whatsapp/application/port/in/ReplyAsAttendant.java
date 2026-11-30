package com.atendeai.whatsapp.application.port.in;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface ReplyAsAttendant {

  void reply(TenantId tenantId, UUID conversationId, String text);
}
