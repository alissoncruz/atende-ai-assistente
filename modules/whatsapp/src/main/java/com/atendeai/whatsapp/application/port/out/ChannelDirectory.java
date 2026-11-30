package com.atendeai.whatsapp.application.port.out;

import com.atendeai.shared.TenantId;
import java.util.Optional;

public interface ChannelDirectory {

  Optional<TenantId> tenantOf(String phoneNumberId);

  Optional<String> phoneNumberIdOf(TenantId tenantId);
}
