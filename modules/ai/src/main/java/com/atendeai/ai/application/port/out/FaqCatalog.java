package com.atendeai.ai.application.port.out;

import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.shared.TenantId;
import java.util.List;

public interface FaqCatalog {

  List<FaqEntry> list(TenantId tenantId);

  String fallbackText(TenantId tenantId);
}
