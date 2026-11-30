# Stage barato: Railway e Neon

A aplicação sobe de um `Dockerfile` na raiz. O Postgres 16 fica no Neon, fora do Railway. Este guia não cria conta e não faz deploy.

O perfil Spring é `stage`. Ele não tem senha, URL nem chave. Os segredos ficam nas variáveis do Railway e, no laptop, no `.env`.

## 1. Contas

Crie estas contas:

1. [Neon](https://neon.tech): um projeto com Postgres 16, na região mais próxima de quem vai usar o webhook.
2. [Railway](https://railway.com): um projeto com um serviço só, a API. Não crie Postgres no Railway.
3. App da Meta com o produto WhatsApp, em [developers.facebook.com](https://developers.facebook.com).
4. Chave de API na OpenAI, para o modelo `gpt-4o-mini`.

## 2. Papel do banco

O papel que conecta na aplicação é `atendeai_stage`. Ele é `NOSUPERUSER` e `NOBYPASSRLS`. O papel `atendeai_app` também existe: é `NOLOGIN`, `NOSUPERUSER` e `NOBYPASSRLS`. A aplicação faz `SET LOCAL ROLE atendeai_app` dentro da transação. As tabelas de negócio usam RLS com `FORCE`. Superusuário e `BYPASSRLS` ignoram essa trava.

O botão de novo papel da Neon inclui o papel em `neon_superuser`. Esse grupo pode ter `BYPASSRLS`. Não use o papel dono do projeto, nem um papel criado por esse botão, na variável da aplicação.

No editor SQL do Neon, com o papel dono do projeto, troque `NOME_DO_BANCO` e a senha. A senha fica só no Neon e no Railway.

```sql
CREATE ROLE atendeai_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOINHERIT;

CREATE ROLE atendeai_stage
  LOGIN
  PASSWORD 'troque-esta-senha'
  NOSUPERUSER
  NOBYPASSRLS
  NOCREATEDB
  NOINHERIT;

GRANT atendeai_app TO atendeai_stage WITH ADMIN OPTION;
GRANT CONNECT ON DATABASE NOME_DO_BANCO TO atendeai_stage;
GRANT USAGE, CREATE ON SCHEMA public TO atendeai_stage;
```

`WITH ADMIN OPTION` deixa o Flyway executar `GRANT atendeai_app TO CURRENT_USER`, que já está na migração `V2`. O `CREATE` no schema `public` deixa o Flyway criar as tabelas.

Confira antes de apontar a aplicação:

```sql
SELECT r.rolname, r.rolsuper, r.rolbypassrls, r.rolcanlogin, r.rolinherit,
       ARRAY(
         SELECT b.rolname
           FROM pg_auth_members m
           JOIN pg_roles b ON b.oid = m.roleid
          WHERE m.member = r.oid
       ) AS member_of
  FROM pg_roles r
 WHERE r.rolname IN ('atendeai_stage', 'atendeai_app');
```

O resultado tem de ser este:

- `atendeai_stage`: `rolsuper` falso, `rolbypassrls` falso, `rolcanlogin` verdadeiro, membro de `atendeai_app`, fora de `neon_superuser`.
- `atendeai_app`: `rolsuper` falso, `rolbypassrls` falso, `rolcanlogin` falso.

## 3. Serviço no Railway

1. No Railway, crie um serviço a partir do repositório `alissoncruz/atende-ai-assistente`, branch `main`.
2. O `Dockerfile` da raiz é o build. O `railway.toml` marca o builder `DOCKERFILE`, o healthcheck `/actuator/health`, o timeout de 300 segundos e o restart `ON_FAILURE`. Não há start command: vale o `ENTRYPOINT` da imagem. O processo roda como o usuário `atendeai` (uid 10001).
3. Se o painel não aplicar o `railway.toml`, repita no serviço: builder Dockerfile, healthcheck path `/actuator/health`, timeout 300. Arquivo `railway.toml` na raiz deixa de ser lido em 2027-01-01. O `Dockerfile` na raiz continua sendo o build.
4. Gere o domínio HTTPS do serviço. A Meta só chama HTTPS na porta 443.

O healthcheck do Docker e o do Railway usam o mesmo caminho, `/actuator/health`. Com o banco no ar, a resposta é `{"status":"UP"}`. Detalhe de saúde fica oculto.

## 4. Variáveis

Grave no serviço do Railway. Não grave no Git.

| Variável | Valor |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `stage` |
| `DATABASE_URL` | connection string direta do Neon, com o usuário `atendeai_stage` |
| `WHATSAPP_APP_SECRET` | segredo do app da Meta |
| `WHATSAPP_VERIFY_TOKEN` | texto que você escolhe e repete na Meta |
| `WHATSAPP_ACCESS_TOKEN` | token de acesso da Graph API, para o envio |
| `OPENAI_API_KEY` | chave da OpenAI |

`PORT` o Railway injeta. O perfil `stage` sobe a API nessa porta. Sem o perfil `stage`, o processo escuta 8080 e o proxy do Railway não alcança a aplicação.

A connection string direta não tem `-pooler` no host. O host com `-pooler` passa pelo PgBouncer e quebra o `SET LOCAL ROLE` e o lock do Flyway. No painel da Neon, copie a connection string direta e troque usuário e senha para `atendeai_stage`. Forma:

```text
postgresql://atendeai_stage:SENHA@ep-xxxx.regiao.aws.neon.tech/NOME_DO_BANCO?sslmode=require
```

O perfil `stage` converte `postgres://` e `postgresql://` para JDBC. A senha sai da URL e vai para `SPRING_DATASOURCE_PASSWORD`. `sslmode` ausente vira `require`. `channel_binding` vira o parâmetro JDBC `channelBinding`.

Caminho alternativo, sem `DATABASE_URL`:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://HOST:5432/NOME_DO_BANCO?sslmode=require
SPRING_DATASOURCE_USERNAME=atendeai_stage
SPRING_DATASOURCE_PASSWORD=SENHA
```

Se `SPRING_DATASOURCE_URL` existir, `DATABASE_URL` é ignorada. Usuário e senha vêm de `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`. Se a URL JDBC não tiver `sslmode`, o perfil acrescenta `sslmode=require`.

Se `DATABASE_URL` for usada e `SPRING_DATASOURCE_USERNAME` ou `SPRING_DATASOURCE_PASSWORD` também estiver definida, a variável explícita substitui o valor tirado da URL. Senha com `@`, `:` ou `/` fica mais simples nas três variáveis JDBC, sem codificar.

O pool do perfil `stage` tem 5 conexões, para caber no limite do Neon.

O código lê `WHATSAPP_APP_SECRET`, `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_ACCESS_TOKEN` e `OPENAI_API_KEY`. `WHATSAPP_GRAPH_BASE_URL` é opcional: sem ela, o envio usa `https://graph.facebook.com/v21.0`. O phone number id não é variável. É a coluna `whatsapp_channel.phone_number_id`, e o envio usa o id gravado nessa tabela.

## 5. Primeiro deploy

Faça o deploy e espere `/actuator/health` responder `UP`. Nesse momento o Flyway já rodou com `atendeai_stage`.

Se a migração falhar em `GRANT atendeai_app`, o `WITH ADMIN OPTION` do passo 2 não foi aplicado. Corrija o papel e rode o deploy de novo.

Confira o RLS com o papel dono do projeto:

```sql
SELECT c.relname, c.relrowsecurity, c.relforcerowsecurity
  FROM pg_class c
  JOIN pg_namespace n ON n.oid = c.relnamespace
 WHERE n.nspname = 'public'
   AND c.relkind = 'r'
 ORDER BY 1;
```

`identity_tenant`, `whatsapp_channel`, `whatsapp_conversation` e `whatsapp_message` ficam com os dois flags verdadeiros. `flyway_schema_history` e `event_publication` são tabelas técnicas. O tenant do outbox vai no payload do evento.

Rode de novo a consulta de papéis do passo 2. `atendeai_app` precisa existir.

## 6. Tenant e número da Meta

Não há endpoint HTTP para cadastrar tenant nem canal. Conecte como `atendeai_stage` e grave os dois, com o mesmo `SET LOCAL ROLE` que a aplicação usa. Troque os UUIDs, o nome e o phone number id (WhatsApp → API Setup na Meta).

```sql
BEGIN;
SET LOCAL ROLE atendeai_app;
SELECT set_config('app.tenant_id', 'UUID-DO-TENANT', true);
INSERT INTO identity_tenant (id, tenant_id, name)
VALUES ('UUID-DO-TENANT', 'UUID-DO-TENANT', 'Nome do negocio');
INSERT INTO whatsapp_channel (id, tenant_id, phone_number_id)
VALUES ('UUID-DO-CANAL', 'UUID-DO-TENANT', 'PHONE_NUMBER_ID');
COMMIT;
```

`id` e `tenant_id` do tenant são o mesmo UUID. Sem `app.tenant_id`, o `FORCE ROW LEVEL SECURITY` recusa a linha.

## 7. Webhook na Meta

1. No app da Meta, abra WhatsApp → Configuração → Webhook.
2. Callback URL: `https://SEU-DOMINIO/webhooks/whatsapp`.
3. Verify token: o mesmo texto de `WHATSAPP_VERIFY_TOKEN`.
4. A Meta chama `GET /webhooks/whatsapp` com `hub.mode=subscribe`, `hub.verify_token` e `hub.challenge`. Token certo devolve o challenge. Token errado responde 403.
5. O segredo do app (Configurações do app → Básico → Segredo do app) vai em `WHATSAPP_APP_SECRET`. Esse valor assina o `POST` no header `X-Hub-Signature-256`.
6. O token de acesso da Graph API (WhatsApp → API Setup, ou um token de sistema) vai em `WHATSAPP_ACCESS_TOKEN`. É esse token que autoriza o envio. Ele é outro valor, separado do segredo do app.
7. Assine o campo `messages`.

O `POST` com assinatura inválida responde 403 e não grava mensagem. O phone number id do payload tem de ser o da tabela `whatsapp_channel`.

## 8. Laptop

```bash
cp .env.example .env
```

Preencha `POSTGRES_PASSWORD` e `SPRING_DATASOURCE_PASSWORD`. Para falar com a Meta ou com a OpenAI a partir do laptop, preencha também `WHATSAPP_APP_SECRET`, `WHATSAPP_VERIFY_TOKEN`, `WHATSAPP_ACCESS_TOKEN` e `OPENAI_API_KEY`.

```bash
docker compose up --build
```

A saúde local fica em `http://localhost:8080/actuator/health`.

O compose sobe Postgres 16 e a API. O `.env` entra no container e fica fora do Git. O compose zera `SPRING_PROFILES_ACTIVE` e aponta o JDBC para o serviço `postgres`, sem TLS. O usuário desse Postgres é superusuário, no mesmo desenho do CI, e serve só para o laptop. O stage usa `atendeai_stage`.

O CI constrói a imagem com `docker build` e não publica em registry.
