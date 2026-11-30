package com.atendeai.ai.application.port.in;

import com.atendeai.ai.application.port.out.FaqAdmin.FaqRecord;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.UUID;

public interface ManterFaq {

  UUID criar(TenantId tenantId, String question, String answer);

  List<FaqRecord> listar(TenantId tenantId);

  void atualizar(TenantId tenantId, UUID id, String question, String answer);

  void apagar(TenantId tenantId, UUID id);

  String lerFallback(TenantId tenantId);

  void salvarFallback(TenantId tenantId, String text);
}
