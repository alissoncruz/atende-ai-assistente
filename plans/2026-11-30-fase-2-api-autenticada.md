# Plano: Fase 2 — API autenticada

Data: 2026-11-30
Repositório: produto
Status: proposto

## Objetivo

Abrir a API do atendente com login do dono, tenant vindo do usuário, FAQ editável e envio mais seguro, sem UI.

## Fora de escopo

- CRM, agenda, follow-up, billing e onboarding. O `docs/modules/MVP.md` ainda chama isso de fase de conversão. Esta fase não faz essa conversão.
- Tela, app mobile e convite de outros usuários.
- Reset de senha por e-mail, login social e MFA.
- RAG, pgvector e template pago da Meta (HSM).
- Provedor de métrica, tracing e APM.
- Chamada real à Meta ou à OpenAI no CI.
- Correção do `application.yml`: na main atual `spring.modulith` já está sob `spring`. Não há passo para isso.
- Edição de `.cursor/` e linha em `features.log`. Este plano permanece `proposto`.

## Módulos

- `identity`: dono de usuário, senha, signup e login. Não lê tabela de outro módulo.
- `apps/api`: filtro HTTP, JWT e o `SET LOCAL` do tenant autenticado. Webhook da Meta continua fora desse filtro.
- `whatsapp`: leitura da conversa, envio, janela de 24 horas e o conserto do `sent`. Casos de uso da Fase 1 são reutilizados.
- `ai`: CRUD de FAQ e `ai_settings`, e o histórico recente no prompt. Não lê tabela de `whatsapp`.
- `shared`: no máximo o contrato do usuário autenticado, se o filtro e os módulos precisarem do mesmo valor. Sem regra de negócio.
- `crm`, `scheduling`, `followup`, `analytics`, `billing` e `onboarding` ficam parados.

## Decisão DEC-08

Três caminhos reais. A implementação usa a recomendação, a menos que o dono escolha outro antes de gravar `Status: aceito`.

1. JWT próprio, Spring Security e senha com BCrypt.
   Prós: fica dentro do monólito. Signup e login são dois casos de uso. Não nasce outro serviço. Custo de licença zero. O segredo do token é uma variável de ambiente.
   Contras: o AtendeAI guarda o hash e emite o token. Reset de senha, rotação e login social ficam para depois.
2. OAuth2/OIDC com Keycloak no nosso ambiente.
   Prós: padrão aberto, usuários e papéis fora do domínio, evolução para vários clientes.
   Contras: mais um serviço para subir, backup e upgrade. Custo de licença zero, custo de operação de um processo extra. Grande para o MVP de um dono por tenant.
3. OAuth2/OIDC com Auth0 ou equivalente hospedado.
   Prós: login pronto e faixa gratuita inicial.
   Contras: o login sai da nossa rede. A faixa gratuita tem teto. Acima dela o custo é recorrente do provedor, além da hospedagem que o app já tem. O MVP fica acoplado a um console externo.

Recomendação: a opção 1. O MVP tem um dono por negócio e a API já é o próprio monólito. Keycloak ou Auth0 entram se aparecer login social ou mais de um produto.

## Passos

O tamanho abaixo é a superfície da mudança, não um prazo. Cada incremento é um pull request com `mvn -B verify` verde. O código só começa depois de `Status: aceito`.

Onda A, em paralelo: 1, 5 e 7. Não se editam.
Onda B, em paralelo, depois da anterior: 2 depende de 1. 6 depende de 5.
Onda C, em paralelo, depois do 2: 3 e 4.
Onda D, por último: 8, para não brigar com os arquivos de envio e de prompt.

### Incremento 1 — Signup e login

Tamanho: médio. Módulo `identity`.

1. Tabela nova do usuário, migração seguinte à última da main. Colunas: id, `tenant_id`, e-mail único, hash BCrypt, papel `owner`. Sem chave estrangeira para outro módulo. RLS com `FORCE`.
2. O login busca o usuário por e-mail antes de saber o tenant. A busca passa por função `security definer`, no mesmo espírito de `whatsapp_resolve_tenant`. A policy normal não abre a tabela inteira.
3. Caso de uso `AbrirNegocio`: cria o tenant e o usuário dono na mesma transação. A senha nunca entra em log nem volta na resposta.
4. Caso de uso `Entrar`: confere o hash e devolve um JWT de acesso, curto, com `sub` e `tenant_id`. O segredo é `JWT_SECRET`, só no ambiente.
5. Testes de domínio sem Spring: senha fraca ou vazia recusada, e-mail duplicado, hash não é a senha. Teste de integração: dois tenants, a sessão de um não lê o usuário do outro.

### Incremento 2 — Tenant do usuário

Tamanho: pequeno. Módulo `apps/api`, chamando `identity`. Depende do 1.

1. Filtro Spring Security nas rotas `/api/**`. Sem Bearer válido, 401. O webhook `/webhooks/whatsapp` não passa por esse filtro.
2. O `tenant_id` do JWT abre a transação com `SET LOCAL ROLE atendeai_app` e `set_config('app.tenant_id', ...)`. Um campo `tenant_id` no body é ignorado.
3. Teste: token do tenant A não lê linha do tenant B. Body com outro tenant não muda o `app.tenant_id`. Webhook segue só com a assinatura da Meta.

### Incremento 3 — API do atendente

Tamanho: médio. Módulo `whatsapp`. Depende do 2.

1. Portas de leitura no `whatsapp`: listar conversas do tenant e ler o histórico. O adapter traduz para JSON. O domínio não vê HTTP.
2. Assumir chama o caso de uso de handoff da Fase 1. Responder chama `ReplyAsAttendant`. Devolver chama `ReturnConversationToBot`.
3. Nenhuma rota recebe tenant no body. O tenant é o do filtro.
4. Testes: dono lista só as próprias conversas. Resposta do atendente grava mensagem de saída. Devolver põe a conversa em `bot`. Isolamento entre dois tenants.

### Incremento 4 — FAQ e ai_settings

Tamanho: pequeno. Módulo `ai`. Depende do 2. Pode ir junto com o 3.

1. Casos de uso para criar, listar, atualizar e apagar FAQ, e para ler e gravar o texto de fallback em `ai_settings`.
2. Tabelas da Fase 1. Sem migração nova, a menos que falte uma coluna. RLS já existe.
3. O limite de 20 entradas e 4000 caracteres continua valendo no prompt.
4. Testes: CRUD do tenant A não aparece para o B. Texto vazio é recusado no domínio.

### Incremento 5 — Sent depois do HTTP 200

Tamanho: pequeno. Módulo `whatsapp`. Pode ir junto com o 1.

1. Hoje `OutboundDelivery` chama a Graph API e só então grava `sent`. Se o processo cai no meio, o retry pode enviar de novo.
2. Assim que o corpo da resposta 200 for lido, gravar `provider_message_id` numa transação curta, antes de qualquer outro passo. Status `sent` usa esse id.
3. No retry: se o id do provedor já existe, não chama a Graph API. Se o status é `failed` ou não há id, pode enviar de novo.
4. O que sobra: queda entre o 200 da Meta e o commit desse id. O plano não promete eliminar essa janela. Ela fica menor e explícita.
5. Teste com HTTP falso: 200, interrupção antes do `sent`, segunda passagem não chama a rede. 500 continua podendo tentar de novo.

### Incremento 6 — Backoff e janela de 24 horas

Tamanho: pequeno. Módulo `whatsapp`. Depende do 5. Pode ir junto com o 2.

1. Migração nova: instante da última mensagem do cliente na conversa. O webhook preenche. Não editar migrações antigas.
2. Mensagem livre só se essa marca tiver menos de 24 horas. Fora da janela, o envio termina com falha `fora_da_janela`, sem retry. Template HSM fica de fora.
3. Trocar o laço imediato de três tentativas por backoff só em 429 e 5xx. Sugestão: 1 s, 4 s e 16 s, com teto. 4xx que não seja 429 não repete.
4. Teste com HTTP falso: 500 gera espera e nova tentativa. Erro de janela gera uma tentativa só. Dois tenants não misturam a marca de tempo.

### Incremento 7 — Histórico no prompt

Tamanho: pequeno. Módulos `whatsapp` e `ai`. Pode ir junto com o 1 e o 5.

1. Porta síncrona na API aberta do `whatsapp`: últimas mensagens da conversa, com teto de 10 e o mesmo orçamento de caracteres do FAQ. O `ai` não lê a tabela.
2. O caso de uso do `ai` pede esse trecho depois de abrir o tenant do evento e antes da porta do modelo. `MessageReceived` continua com o texto atual.
3. Teste de domínio do recorte. Teste de integração: o fake do modelo vê o histórico do tenant certo e não vê o do outro. `verify()` do Modulith segue sem ciclo.

### Incremento 8 — Métricas básicas

Tamanho: pequeno. Módulos `whatsapp`, `ai` e `apps/api`. Depois de 3, 4, 6 e 7.

1. Contadores Micrometer, sem vendor novo: mensagens recebidas, mensagens enviadas, erro de envio, handoff e latência da chamada do modelo.
2. Tag de `tenant_id` é permitida. Corpo, telefone e prompt não entram na tag nem no log.
3. Não abrir `/actuator/metrics` no público. O health da Fase 0 continua o único endpoint exposto.
4. Teste: um envio e um handoff movem o contador certo. O do tenant A não é o do tenant B quando a tag existe.

## Como provar

- Cada incremento fecha com `mvn -B verify` e o Postgres do CI.
- Fluxo com HTTP falso e modelo fake: dono entra, vê só o próprio tenant, edita o FAQ, a resposta sai, o handoff cala a IA, o atendente responde e devolve a conversa.
- Token de outro tenant, ou `tenant_id` no body, não lê linha alheia.
- Log sem senha, sem JWT, sem token da Meta, sem corpo e sem prompt.

## Riscos

- A recomendação da DEC-08 pode ser trocada antes do aceite. Se for Keycloak ou Auth0, o incremento 1 muda de dono: o provedor guarda a senha e o monólito só valida o token.
- E-mail único global. Dois negócios não compartilham o mesmo login neste MVP.
- Função `security definer` do login é um atalho estreito. Ela devolve só o necessário para autenticar, não a lista de usuários.
- JWT em memória do cliente. Vazamento do `JWT_SECRET` permite forjar tenant. O segredo não entra no Git.
- A janela de 24 horas usa o relógio do banco. Fora dela o envio falha de propósito.
- A janela mínima entre o HTTP 200 e o commit do id da Meta continua existindo.
- Métrica com tag de tenant em alta cardinalidade. Não mandar para um vendor nesta fase.
- Convite de atendente não existe. Quem atende é o dono. Se o dono quiser equipe, isso é outro plano.

## Log

fase-2-api-autenticada — abre a API do atendente com login, tenant do usuário, FAQ e envio mais seguro.
