package com.atendeai.shared;

import java.util.UUID;

public interface DomainEvent {

  UUID tenantId();
}
