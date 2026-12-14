# PRD — Sistema de Gestão e Indicadores da Ala (Etapa 1)

> Revisão 2 — baseline Java + Spring Boot | 12/12/2026

## 1. Objetivo e Proposta de Valor
Centralizar o cadastro de metas anuais, o controle de discursantes e o registro periódico dos indicadores operacionais e eclesiásticos da Ala em uma aplicação executada inicialmente em ambiente local (`localhost`), substituindo planilhas dispersas por painéis visuais interativos que calculam automaticamente médias, acumulados, metas dinâmicas inteiras e comparativos entre anos.

---

## 2. Perfis de Usuário / Personas
* **Operador / Secretário (Usuário Local do MVP):** Responsável por configurar as metas anuais, lançar os registros diários e mensais dos indicadores, corrigir eventuais lançamentos e gerenciar a escala e os convites dos discursantes.
* **Liderança / Bispado (Consumidor Analítico):** Utiliza os relógios de metas (*gauges*), tabelas consolidadas e gráficos comparativos para acompanhar o progresso da unidade ao longo do ano e orientar ações.

---

## 3. Requisitos Funcionais

### A. MVP — Essencial (Foco Atual: Dados, CRUDs e Gráficos Locais)

* **RF01 — Gestão de Metas Anuais (CRUD):**
  * Cadastro, edição, listagem e exclusão de metas por `ano` e `indicador`.
  * **Indicadores com meta configurável:**
    1. Frequência Sacramental
    2. Batismos
    3. Membros Participantes
    4. Membros Retornando
    5. Recomendações do Templo
    6. Ofertas de Jejum
  * Serve como linha de base para os relógios da Página Inicial e para as retas/séries de meta nos gráficos de cada módulo.

* **RF02 — Página Inicial (Painel de Indicadores):**
  * Exibição dos relógios de progresso (*gauges*) das 6 metas cadastradas para o ano selecionado.
  * Tabela consolidada das metas logo abaixo dos relógios (exibindo meta anual, realizado atual, percentual atingido e saldo/média conforme o indicador).
  * Seletor global de `ano` na página.

* **RF03 — Discursantes e Gerador de Convites:**
  * Listagem filtrável por `ano` contendo: `Nome`, `Data`, `Tema`, `Posição`, `ultima_vez` (data do último discurso anterior da mesma pessoa) e `vez_no_ano` (contagem automática de discursos daquela pessoa no ano filtrado).
  * Cadastro (`Nome`, `Data`, `Tema`, `Posição`) e edição (`Nome`, `Data`, `Tema`).
  * Configuração/edição do template padrão de mensagem de convite.
  * Botão de ação por linha para gerar o convite preenchido automaticamente com os dados do discursante.

* **RF04 — Frequência Sacramental:**
  * Cadastro (`POST` com `Data` e `Valor`), edição via modal (`PUT`) e listagem (`GET` com `Data`, `Valor`, `Ano` e `Mês`).
  * **Gráfico diário:** seletor de múltiplos anos para composição e alternância entre **modo sequencial** (linha contínua cronológica) e **modo comparação ano a ano** (sobreposição por período do ano).
  * **Gráfico de média mensal:** comparação entre anos selecionados, exibição da média geral dos anos e linha horizontal da meta do ano.

* **RF05 — Batismos:**
  * Cadastro de batismos com `Nome`, `Data` (mês/ano) e `Organização` (valores fixos: *Élderes*, *Sociedade de Socorro*, *Rapazes*, *Moças*, *Primária*).
  * **Gráfico de barras por organização e total:** filtros por organização e por ano.
  * **Gráfico evolutivo mês a mês:** seletor de ano e alternância entre **modo mensal** e **modo acumulado** (batismos acumulados vs. meta acumulada).
  * **Regra da Meta Mensal Dinâmica (Ano Atual):** Para os meses restantes do ano corrente, o sistema deve calcular a meta mensal necessária dividindo o saldo restante da meta anual pelos meses restantes, arredondando para **números inteiros** (ex.: usando `Math.ceil` para garantir o atingimento da meta anual sem frações de pessoas).
  * **Listagem nominal:** tabela exibindo os nomes dos batizados filtrados por mês e organização.

* **RF06 — Membros Participantes:**
  * Registro mensal (`Mês/Ano` e `Valor`).
  * Gráfico evolutivo mês a mês exibindo a linha da meta anual e a linha da média do período.

* **RF07 — Membros Retornando:**
  * Registro mensal (`Mês/Ano` e `Valor`).
  * Gráfico evolutivo mês a mês exibindo o andamento do indicador e a linha da meta anual.

* **RF08 — Recomendações do Templo:**
  * Registro mensal categorizado (`Mês/Ano`, `Valor` e `Tipo`: *Total*, *Limitadas* ou *Investidura*).
  * Visualização comparativa mês a mês discriminando os tipos e confrontando com a meta anual.

* **RF09 — Ofertas de Jejum:**
  * Registro mensal completo: `Mês/Ano`, `Quantidade de doadores`, `Valor arrecadado`, `Valor gasto`, `Doadores de primeira vez no mês` e `Doadores recorrentes` (pessoas que doaram em todos os meses do período).
  * Gráfico de linha de **gastos por mês**.
  * Gráfico de **arrecadação por mês** com exibição da **média anual** e da **reta da meta do ano**.
  * Indicador/série do **acumulado de doadores únicos** (que fizeram pelo menos uma doação no ano).

---

### B. Versões Futuras (Pós-Estabilização dos Dados Locais)
* **RF10 — Frequência Nominal (JSON):** Registro e exibição em tabela dos payloads JSON de presentes (`presents`) e ausentes (`faults`) vinculados às datas de reunião sacramental.
* **RF11 — Atas de Reunião e Google Drive:** Editor estruturado de atas por data e tipo de reunião (`TextMeeting`), com persistência local e exportação automática para Google Docs no Google Drive.
* **RF12 — Chat Analítico com IA:** Assistente conversacional usando `Embedding` (busca vetorial) e consultas estruturadas sobre atas, frequência e indicadores via Gemini API com fallback para OpenRouter.
* **RF13 — Mensageria via WhatsApp:** Integração para envio automatizado de convites de discursantes, avisos e respostas.
* **RF14 — Autenticação e Controle de Acesso (Pré-Deploy):** Telas de login (e-mail e senha), cadastro (nome, e-mail, senha e confirmação) e proteção de rotas antes da publicação em servidor remoto.

---

## 4. Requisitos Não Funcionais
* **Execução 100% Local:** O MVP deve operar integralmente em ambiente local (`localhost`) sem dependência de autenticação ou APIs externas.
* **Desempenho e Reatividade:** Trocas de filtro de ano, alternância entre modos de gráfico (sequencial/comparativo e mensal/acumulado) e recálculos de médias/metas devem responder em menos de `300 ms`.
* **Consistência de Dados:** Validação de tipos numéricos (inteiros para contagens e batismos; decimais para valores monetários de jejum) e suporte completo a edição/exclusão para correção de lançamentos.
* **Preparação Arquitetural (Fases Futuras):** O schema do banco já deve contemplar ou isolar entidades futuras (`User`, `TextMeeting`, `Embedding` e campos JSON de frequência) para evitar refatorações estruturais ao avançar para as Fases 2 e 3.

---

## 5. Fora de Escopo (Nesta Etapa)
* Telas de login, cadastro de conta, sessões de usuário e permissões (RBAC).
* Integrações com Google Drive/Docs, API do Gemini, OpenRouter e WhatsApp.
* Importação/visualização de JSON de frequência nominal e editor de atas de reunião.
* Deploy em nuvem, esteira de CI/CD e monitoramento remoto.

---

## 6. Notas de Alinhamento com o Diagrama Inicial de Entidades
Com base no rascunho de classes apresentado, alguns pontos importantes já ficam mapeados para refinarmos na **Etapa 4 (Modelagem do Banco de Dados)**:
1. **Unificação vs. Especialização (`FollowUp`):** No seu diagrama, `FollowUp` usa um `TargetEnum` para agrupar indicadores mensais. Isso funciona muito bem para *Membros Participantes*, *Membros Retornando* e *Recomendações* (desde que o enum diferencie os 3 tipos de recomendação). Já **Batismos** precisará de uma entidade própria (`Baptism`) ou registro individualizado, pois exige armazenar o `nome` do batizado e a `organização` para alimentar a listagem nominal e o gráfico por organização.
2. **Campos de `Fasting` (Jejum):** Além de `value` (arrecadação), `first_donation` e `times_month` (recorrentes), será necessário incluir `donors_count` (quantidade de doadores no mês) e `expense_value` (gastos no mês) para atender a todos os gráficos do módulo.
3. **Nomenclatura e Tipos:** Na etapa de modelagem, ajustaremos pequenos detalhes de digitação do rascunho (`Spearker` → `Speaker`, `mouth` → `month`, `faults` → `absents` ou `faults`) e separaremos valores monetários (`BigDecimal` em Java / `numeric` no PostgreSQL) de contagens (`int`).

---

## 7. Baseline técnica da revisão Java

O backend será uma API REST em Java 21 LTS e Spring Boot 4.1.x, organizada por módulos de domínio. O frontend Angular, PostgreSQL 16 com pgvector, o escopo do MVP e as fases futuras permanecem os mesmos. As etapas 3 a 7 detalham a implementação. O MVP sem login é estritamente local e deve usar dados fictícios até que as salvaguardas de acesso estejam implementadas.

As divergências existentes entre o PRD e as especificações posteriores (convite editável versus PDF estático, entre outras) estão registradas no README; não constituem requisitos novos aprovados.
