# Plano: Fase 1 — WhatsApp e IA

Data: 2026-11-30
Repositório: produto
Status: proposto

## Objetivo

Receber uma mensagem da WhatsApp Cloud API, responder com GPT-4o mini ou com fallback, e passar a conversa a um humano, com tenant isolado e eventos no outbox.

## Fora de escopo

- Fases 2 a 4: CRM, agenda, follow-up, analytics, billing e onboarding.
- Login, senha, JWT e tela do atendente.
- RAG, embedding e pgvector, no caminho recomendado.
- JPA, broker externo e imagem de container.
- Chamada real à Meta ou à OpenAI no CI.
- API pública para editar a base de conhecimento.
- Edição de `.cursor/` e linha em `features.log`.

## Módulos

- `shared`: ganha o valor `TenantId`. Não ganha regra de negócio.
- `identity`: dono do tenant. Ninguém lê a tabela dele.
- `whatsapp`: webhook, ACL, conversa, handoff e envio. Publica e escuta os eventos do canal.
- `ai`: escuta o canal, decide a resposta e chama a porta do modelo. Depende de `whatsapp`. `whatsapp` não depende de `ai`.
- `apps/api`: junta os locais do Flyway e o registry JDBC do Modulith. Sem caso de uso.
- `crm`, `scheduling`, `followup`, `analytics`, `billing` e `onboarding` ficam parados.

## Passos

A fase não cabe num pull request. São quatro incrementos, nesta ordem, cada um com `mvn -B verify` verde. Este arquivo segue `proposto`. O código de cada incremento só começa depois que o dono gravar `Status: aceito`.

### Incremento 1 — Tenant, RLS e outbox

1. Colocar `TenantId` em `com.atendeai.shared`, sem Spring e sem JPA.
2. No módulo `identity`, criar a tabela do tenant com `tenant_id` igual ao id. Migração nova, a partir de `V2`. A `V1` da Fase 0 permanece.
3. Cada módulo dono de tabela passa a ter o próprio SQL no jar. `apps/api` lista esses locais no Flyway. Sem chave estrangeira entre módulos.
4. Toda tabela de negócio ganha `tenant_id` e RLS com `FORCE`. A policy usa `current_setting('app.tenant_id', true)`. O caso de uso abre a transação e aplica `SET LOCAL` com o tenant do evento ou do canal. `SET LOCAL` acaba no commit e não vaza pelo pool.
5. A busca do número de WhatsApp, antes de saber o tenant, passa por uma função `security definer` que só devolve o `tenant_id`. O papel da aplicação não recebe `BYPASSRLS`.
6. Adicionar o registry JDBC do Spring Modulith no Postgres (outbox). A publicação ocorre na mesma transação da escrita. Sem broker.
7. Prova: dois tenants no mesmo banco; a sessão do tenant A não lê linha do tenant B. O `verify()` do Modulith continua verde.

### Incremento 2 — Entrada do WhatsApp

1. Adapter de entrada em `whatsapp`: verificação `GET` do webhook e `POST` com `X-Hub-Signature-256` sobre o corpo cru. Segredo e verify token só por variável de ambiente.
2. ACL traduz o payload da Meta para o domínio. O domínio não vê JSON, HTTP nem SDK.
3. Caso de uso grava a mensagem e a conversa, com `tenant_id`. Modo humano não publica evento para a IA.
4. Publicar `MessageReceived` na API aberta de `whatsapp` (pacote raiz ou `@NamedInterface`). O registry persiste o evento.
5. Prova: assinatura inválida responde sem gravar e sem evento. Assinatura válida grava, isola o tenant e deixa a linha no outbox. Sem rede externa.

### Incremento 3 — Resposta da IA

Caminho recomendado, enquanto a decisão da base de conhecimento não mudar.

1. Porta de saída do modelo em `ai`, implementada só no adapter com Spring AI e GPT-4o mini. O domínio não importa Spring AI nem SDK da OpenAI. A chave fica em variável de ambiente.
2. Base do tenant: entradas curtas de pergunta e resposta, tabela do módulo `ai`, com `tenant_id` e RLS. O caso de uso carrega só as entradas desse tenant, até um limite configurável, e as entrega à porta como contexto.
3. O domínio devolve resposta, desconhecido ou pedido de humano. Desconhecido vira o texto de fallback do tenant. Pedido de humano não chama o modelo de novo.
4. O listener de `ai` escuta `MessageReceived`, reabre o tenant a partir do evento e publica, na API de `whatsapp`, `ReplyRequested` ou `HandoffRequested`. O domínio de `ai` não referencia esses tipos.
5. Prova: teste de domínio sem Spring para fallback e handoff. Adapter do modelo com HTTP falso, sem token real. O `verify()` falha se `whatsapp` passar a depender de `ai`.

### Incremento 4 — Envio e handoff

1. `whatsapp` escuta `ReplyRequested` e envia o texto pela Cloud API, no adapter de saída. O id do número sai da tabela do próprio módulo.
2. `HandoffRequested` marca a conversa como humana e envia o aviso de transferência. A mensagem seguinte fica gravada e não publica `MessageReceived`.
3. Prova: HTTP falso no lugar da Graph API. Conversa em modo humano não chama a porta do modelo. CI segue sem segredo da Meta e sem segredo da OpenAI.

## Como provar

- Cada incremento fecha com `mvn -B verify` e o Postgres do CI.
- O fluxo inteiro, com HTTP falso: mensagem assinada entra, a IA devolve texto ou fallback, o outbox conclui, e o handoff impede a resposta seguinte.
- Consulta cruzada de tenant não devolve linha.
- Log sem corpo de conversa e sem credencial.

## Riscos

Decisões ainda abertas. O plano recomenda e não fixa.

- Base de conhecimento. Recomendação: FAQ no prompt, com limite curto por tenant. RAG e pgvector ficam fora. Se o dono escolher RAG antes do aceite, muda só a montagem do contexto; a porta do modelo permanece.
- Autenticação. Recomendação: sem login nesta fase. A confiança do webhook é a assinatura da Meta. O handoff é estado da conversa. A tela do atendente espera essa decisão.
- Hospedagem. Recomendação: sem imagem e sem provedor. A URL pública do webhook fica em variável de ambiente quando existir ambiente. A prova é local e no CI.
- Observabilidade avançada. Recomendação: manter o log da Fase 0, incluir tenant id e o desfecho (resposta, fallback, handoff), sem corpo e sem credencial. Sem vendor de métrica, tracing ou APM. Lead, agendamento e conversão continuam nas fases seguintes (`docs/architecture/OBSERVABILITY.md`).

Outros riscos:

- Ciclo entre `ai` e `whatsapp`. Os dois sentidos de evento quebram o `verify()`. Por isso os tipos de evento do canal ficam em `whatsapp` e só `ai` depende de `whatsapp`.
- A tabela técnica do registry segue o esquema do Modulith e pode não ter `tenant_id`. O tenant vai no payload. Tabela de negócio tem `tenant_id` e RLS.
- Dono da tabela ignora RLS se faltar `FORCE`. Superusuário também ignora.
- FAQ grande estoura o prompt. O limite configurável existe para isso.
- Corpo do webhook lido duas vezes invalida a assinatura. O adapter usa os bytes crus uma vez.
- Segredo da Meta ou da OpenAI em log ou em Git.

## Log

fase-1-whatsapp-ia — recebe mensagem de WhatsApp, responde com a IA ou faz fallback e handoff, com tenant e outbox.
