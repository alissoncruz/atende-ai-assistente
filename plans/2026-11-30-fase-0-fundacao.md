# Plano: Fase 0 — fundação

Data: 2026-11-30
Repositório: produto
Status: proposto

## Objetivo

Deixar o monólito compilando, testando e subindo com Java 21, Spring Boot 3, Spring Modulith, PostgreSQL e Flyway, com CI e observabilidade mínima, sem regra de negócio.

## Fora de escopo

- Fases 1 a 4 do MVP: identidade, webhook, resposta da IA, CRM, agenda, follow-up, analytics, billing e onboarding.
- WhatsApp Cloud API e Spring AI (GPT-4o mini). Os pacotes `adapters/out/external` de `whatsapp` e `ai` seguem vazios.
- Porta de saída do módulo `ai` e qualquer cliente HTTP de provedor.
- Tabela de negócio, JPA e modelo de persistência.
- Isolamento de tenant, barramento, outbox, hospedagem e backend de métricas ou tracing.
- Imagem de container e workflow de deploy.
- Edição de `.cursor/` e linha em `features.log`. Este plano permanece `proposto`.

## Módulos

- Raiz: BOM, Java 21 e `.gitignore` do `target/` de cada módulo.
- `apps/api`: aplicação, configuração por ambiente, Flyway, testes de arquitetura e de contexto. Depende dos dez módulos.
- `identity`, `whatsapp`, `ai`, `crm`, `scheduling`, `followup`, `analytics`, `billing`, `onboarding` e `shared`: `package-info` na raiz do pacote e remoção do diretório literal de teste. Nenhum módulo chama outro.
- `shared` entra só como módulo compartilhado do Modulith, sem tipo de negócio.

## Passos

1. Apagar, em cada módulo, o diretório literal `src/test/java/com/atendeai/<módulo>/{domain,application,adapters}/` e o `.gitkeep`. O caminho vai entre aspas, para o shell preservar as chaves. Manter os diretórios reais `domain`, `application` e `adapters`.
2. No `pom.xml` da raiz, manter o parent `com.atendeai:atendeai:0.1.0-SNAPSHOT`. Importar a BOM do Spring Boot 3 e a BOM do Spring Modulith da mesma geração. Fixar o release do compilador em 21.
3. Em cada POM de `modules/*` e em `apps/api`, acrescentar `<relativePath>../../pom.xml</relativePath>` no parent.
4. Trocar `/target/` por `target/` no `.gitignore`, para o build dos módulos ficar de fora do Git.
5. Em `apps/api`, depender dos dez módulos e, só neste módulo, de web, actuator, JDBC, Flyway, driver PostgreSQL e do teste do Modulith. O plugin de empacotamento do Spring Boot fica só aqui.
6. Criar a classe principal em `apps/api`, no pacote `com.atendeai` (pai dos pacotes `com.atendeai.<módulo>` já existentes), com varredura desse pacote e `@Modulithic(sharedModules = "shared")`. O pacote `com.atendeai.api` continua a borda HTTP.
7. Criar `package-info.java` sem import de framework na raiz de cada pacote `com.atendeai.<módulo>`, para o pacote existir no classpath.
8. Configurar o datasource pelas variáveis `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`. A migração `V1` só abre o histórico do Flyway, sem tabela de negócio. O perfil de teste aponta para o Postgres do CI. Segredo de produção fica fora do Git.
9. Expor só o health do actuator. Um filtro em `com.atendeai.api.web` grava o correlation id no MDC a partir do header `X-Correlation-Id`, gerando um id quando o header falta. O log sai estruturado pelo suporte do Spring Boot 3 da BOM e inclui esse id. O log fica sem corpo de mensagem e sem credencial.
10. Testes em `apps/api`: `ApplicationModules.verify()`, ArchUnit impedindo que `..domain..` dependa de Spring, Jakarta Persistence, web ou SDK externo, e um teste de contexto que sobe com Postgres e confere a `V1` no histórico do Flyway. Teste de domínio futuro permanece sem Spring, em `src/test/java/.../domain`.
11. Workflow do GitHub Actions com Java 21, Postgres apenas como serviço do job e `mvn -B verify`.

## Como provar

- `mvn -B verify` com Postgres acessível pelas variáveis de ambiente.
- Job de CI verde no pull request da implementação.
- `ApplicationModules.verify()` falha quando um módulo usa tipo interno de outro.
- O teste ArchUnit falha quando uma classe de `domain` importa framework ou SDK.
- A consulta a `flyway_schema_history` mostra a `V1`, e o banco segue sem tabela de negócio.
- `find modules -type d -name '{domain,application,adapters}'` não imprime diretório.

## Riscos

Decisões ainda abertas. A implementação segue sem escolhê-las.

- Isolamento de tenant. `docs/architecture/BOUNDARIES.md` deixa a estratégia para antes da persistência de negócio. Esta fase fica sem coluna, schema ou banco por tenant, e sem tenant id no log.
- Barramento de eventos e outbox. O Modulith desta fase só verifica fronteira. Ficam de fora o registro de publicação, o broker e a tabela de outbox.
- Hospedagem. O Postgres do workflow é serviço de CI. Ficam de fora a imagem de produção e o provedor.
- Observabilidade além do mínimo. Ficam de fora o vendor de métrica, o tracing e o monitor de integração. Contadores de mensagem, latência da IA, handoff, lead e agendamento esperam as fases do MVP (`docs/architecture/OBSERVABILITY.md`).

Outros riscos da fundação:

- Trocar o parent para `spring-boot-starter-parent` quebra a regra Maven do toolkit.
- Colocar Spring AI, cliente da Cloud API ou JPA em `domain` ou em `shared` acopla o domínio ao provedor. A fase da IA usa porta de saída no módulo `ai`. A fase do WhatsApp usa adapter em `whatsapp`.
- Módulo sem `package-info` fica invisível para o `verify()`.
- Apagar o diretório das chaves sem aspas também apaga `domain`, `application` e `adapters`.

## Log

fase-0-fundacao — sobe a fundação do monólito com Java 21, Spring Boot 3, Modulith, Postgres, Flyway e CI, sem regra de negócio.
