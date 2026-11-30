package com.atendeai.ai.application.port.out;

import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.UUID;

public interface FaqAdmin {

  UUID insert(TenantId tenantId, FaqEntry entry);

  List<FaqRecord> listAll(TenantId tenantId);

  boolean update(TenantId tenantId, UUID id, FaqEntry entry);

  boolean delete(TenantId tenantId, UUID id);

  void saveFallback(TenantId tenantId, String text);

  record FaqRecord(UUID id, String question, String answer) {}
}
