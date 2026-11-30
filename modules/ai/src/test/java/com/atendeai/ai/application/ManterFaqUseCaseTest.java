package com.atendeai.ai.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.ai.application.port.out.FaqAdmin;
import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.application.port.out.TenantSession;
import com.atendeai.ai.application.usecase.ManterFaqUseCase;
import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ManterFaqUseCaseTest {

  @Test
  void rejectsEmptyFaqAndEmptyFallbackBeforeSaving() {
    ManterFaqUseCase useCase = new ManterFaqUseCase(new Immediate(), new UnusedAdmin(), new UnusedCatalog());
    TenantId tenantId = TenantId.generate();

    assertThatThrownBy(() -> useCase.criar(tenantId, "  ", "resposta")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> useCase.salvarFallback(tenantId, "  ")).isInstanceOf(IllegalArgumentException.class);
  }

  private static final class Immediate implements TenantSession {
    @Override
    public void open(TenantId tenantId, Runnable work) {
      work.run();
    }
  }

  private static final class UnusedAdmin implements FaqAdmin {
    @Override
    public UUID insert(TenantId tenantId, FaqEntry entry) {
      throw new AssertionError("nao devia gravar");
    }

    @Override
    public List<FaqRecord> listAll(TenantId tenantId) {
      return List.of();
    }

    @Override
    public boolean update(TenantId tenantId, UUID id, FaqEntry entry) {
      return false;
    }

    @Override
    public boolean delete(TenantId tenantId, UUID id) {
      return false;
    }

    @Override
    public void saveFallback(TenantId tenantId, String text) {
      throw new AssertionError("nao devia gravar");
    }
  }

  private static final class UnusedCatalog implements FaqCatalog {
    @Override
    public List<FaqEntry> list(TenantId tenantId) {
      return List.of();
    }

    @Override
    public String fallbackText(TenantId tenantId) {
      return "";
    }
  }
}
