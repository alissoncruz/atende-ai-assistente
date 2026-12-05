# Plano: conversão — CRM, agenda e follow-up

Data: 2026-12-05
Repositório: produto
Status: proposto

## Objetivo

Transformar o atendimento em lead, agendamento e um lembrete, sem a tela.

## Fora de escopo

- Tela, app e convite de outro atendente.
- Criar lead em toda mensagem recebida.
- Calendário externo, pagamento, billing e analytics.
- Template pago da Meta. Fora da janela de 24 horas o envio que já existe continua falhando.
- RAG e mudança de modelo.
- Chave estrangeira entre módulos.
- Edição de `.cursor/` e linha em `features.log`. Este plano permanece `proposto`.

## Módulos

- `crm`: dono do lead. Não lê tabela de outro módulo.
- `scheduling`: dono do agendamento. Recebe a chamada do `crm` por porta. Publica `AppointmentScheduled`.
- `followup`: escuta `AppointmentScheduled` e pede o envio ao `whatsapp` por porta. Não lê a tabela de conversa.
- `whatsapp`: já envia e já aplica a janela de 24 horas. Ganha uma porta de envio para o lembrete. Não depende de `crm`, `scheduling` nem `followup`.
- `identity`: o tenant continua o do usuário autenticado.
- `ai`, `analytics`, `billing` e `onboarding` ficam parados.

O `docs/modules/MVP.md` chama este corte de Fase 2 — Conversão. Os planos já entregues usaram a Fase 2 para a API autenticada. Este arquivo não reabre essa numeração.

## Passos

Cada incremento é um pull request com `mvn -B verify` verde. O código só começa depois de `Status: aceito`. A migração nova usa o próximo número Flyway livre na main. Tabela nova nasce com `tenant_id` e RLS `FORCE`.

1. Lead. O atendente cria, lista, atualiza e marca ganho ou perdido. O id da conversa é um UUID guardado no lead, sem chave estrangeira. O tenant sai do usuário autenticado. Teste: o lead do tenant A não aparece para o B.
2. Agenda. O `crm` chama a porta `MarcarHorario` do `scheduling`. O agendamento guarda o instante e o id do lead, sem ler a tabela do `crm`. Publica `AppointmentScheduled` com tenant, agendamento, lead, conversa e instante. Teste: dois horários de tenants diferentes não se misturam. O evento fica no outbox.
3. Lembrete. O `followup` escuta `AppointmentScheduled` e chama a porta de envio do `whatsapp` com o texto do lembrete e o id da conversa. O `whatsapp` resolve o cliente e a janela. Fora da janela, não chama a rede. Teste com HTTP falso: um lembrete sai, o outro para na janela, e o tenant B não recebe o texto do A.

Os três são em série. O 2 usa o lead do 1. O 3 usa o evento do 2.

## Como provar

- `mvn -B verify` com o Postgres do CI. Sem chamada real à Meta ou à OpenAI.
- Fluxo: dono entra, cria o lead da própria conversa, marca um horário, o outbox registra `AppointmentScheduled` e o HTTP falso recebe um lembrete só se a janela estiver aberta.
- Token de outro tenant, ou `tenant_id` no body, não lê nem grava linha alheia.

## Riscos

- O UUID da conversa no lead pode apontar para conversa que não existe mais. O envio falha no `whatsapp` e o `followup` não consulta a tabela.
- O lembrete fora da janela de 24 horas não sai. Template da Meta continua fora.
- Lead automático em toda mensagem ficou de fora. Se o dono quiser isso, é outro plano.
- `AppointmentScheduled` carrega o id da conversa para o `followup` não precisar ler o `crm` de novo.

## Log

crm-agenda-followup — transforma o atendimento em lead, agendamento e um lembrete.
