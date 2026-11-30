package com.atendeai.ai.application.usecase;

import com.atendeai.ai.application.port.in.ManterFaq;
import com.atendeai.ai.application.port.out.FaqAdmin;
import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.application.port.out.TenantSession;
import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public final class ManterFaqUseCase implements ManterFaq {

  private final TenantSession session;
  private final FaqAdmin admin;
  private final FaqCatalog catalog;

  public ManterFaqUseCase(TenantSession session, FaqAdmin admin, FaqCatalog catalog) {
    this.session = session;
    this.admin = admin;
    this.catalog = catalog;
  }

  @Override
  public UUID criar(TenantId tenantId, String question, String answer) {
    FaqEntry entry = new FaqEntry(question, answer);
    AtomicReference<UUID> id = new AtomicReference<>();
    session.open(tenantId, () -> id.set(admin.insert(tenantId, entry)));
    return id.get();
  }

  @Override
  public List<FaqAdmin.FaqRecord> listar(TenantId tenantId) {
    AtomicReference<List<FaqAdmin.FaqRecord>> found = new AtomicReference<>();
    session.open(tenantId, () -> found.set(admin.listAll(tenantId)));
    return found.get();
  }

  @Override
  public void atualizar(TenantId tenantId, UUID id, String question, String answer) {
    FaqEntry entry = new FaqEntry(question, answer);
    session.open(
        tenantId,
        () -> {
          if (!admin.update(tenantId, id, entry)) {
            throw new IllegalStateException("faq ausente");
          }
        });
  }

  @Override
  public void apagar(TenantId tenantId, UUID id) {
    session.open(
        tenantId,
        () -> {
          if (!admin.delete(tenantId, id)) {
            throw new IllegalStateException("faq ausente");
          }
        });
  }

  @Override
  public String lerFallback(TenantId tenantId) {
    AtomicReference<String> text = new AtomicReference<>();
    session.open(tenantId, () -> text.set(catalog.fallbackText(tenantId)));
    return text.get();
  }

  @Override
  public void salvarFallback(TenantId tenantId, String text) {
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException("fallback ausente");
    }
    String trimmed = text.trim();
    session.open(tenantId, () -> admin.saveFallback(tenantId, trimmed));
  }
}
