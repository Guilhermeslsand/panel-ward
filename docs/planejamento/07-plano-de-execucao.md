# Plano de Execução Técnico (Fatiamento Vertical) — Sistema de Gestão e Indicadores da Ala (Etapa 7)

> Revisão 2 — baseline Java + Spring Boot | 12/12/2026

## Backlog Técnico — MVP Local

As tarefas abaixo estão ordenadas por dependência técnica e estruturadas em **fatias verticais completas** (Banco de Dados $\rightarrow$ Backend Java/Spring Boot Modular $\rightarrow$ Frontend Angular com PrimeNG & Apache ECharts $\rightarrow$ Testes), permitindo validar cada funcionalidade de ponta a ponta antes de iniciar a próxima.

---

### T-01: Setup da Infraestrutura Local, Banco `pgvector` e Esqueleto Full-Stack

* **Objetivo técnico:**
  * **Infraestrutura:** Criar `docker-compose.yml` na raiz com a imagem `pgvector/pgvector:pg16` (porta `5432`, volume persistente e credenciais locais).
  * **Backend (Java):** Criar projeto Maven `projeto-ala-api` com Java 21, Spring Boot 4.1.x, Maven Wrapper, Spring MVC, Spring Data JPA, PostgreSQL JDBC, Flyway, Validation, Security, Actuator e springdoc 3.x. Configurar perfis, `ddl-auto=validate`, migração V1 para vector e tabelas futuras, auditing e base de soft delete (`@SQLRestriction`, `markDeleted`). Configurar CORS, `@RestControllerAdvice` com `ProblemDetail`, SLF4J/Logback e Swagger UI. No perfil local, bind em loopback e auth desativada apenas explicitamente.
  * **Frontend (Angular):** Criar workspace `projeto-ala-web` (Standalone Components + Signals), instalar **PrimeNG** (`primeng`, `@primeng/themes`, `primeicons`) e **Apache ECharts** (`ngx-echarts` + `echarts`), e construir o *Shell* global (menu lateral + cabeçalho) em `core/` e `shared/`.
* **Dependências:** Nenhuma (tarefa inicial).
* **Critérios de Aceite:**
  * `docker compose up -d` sobe o PostgreSQL; a migração V1 aplicada no startup da API habilita a extensão `vector` sem erros.
  * `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`, executado em `backend/`, inicia a API em `localhost:8080` e disponibiliza Swagger UI.
  * `ng serve` renderiza o layout base em PrimeNG no navegador com navegação funcional entre as rotas vazias dos módulos.
  * Teste de integração básico confirma conexão ativa da API com o banco PostgreSQL.

---

### T-02: Gestão de Metas Anuais (`Targets`)

* **Objetivo técnico:**
  * **Banco & Backend (`modules/targets/`):** Criar `Target.java` e `TargetType.java` (`SACRAMENT`, `BAPTISM`, `PARTICIPATING_MEMBERS`, `RETURNING_MEMBERS`, `RECOMMENDATIONS`, `FASTING`), criar `V2__create_targets.sql` via Flyway com índice único parcial em `(indicator_type, year) WHERE deleted_at IS NULL`. Implementar `TargetRepository`, `TargetService` (validação de duplicidade e valor $> 0$), DTOs (`schema/`) (`CreateTargetRequest`, `UpdateTargetRequest`, `TargetResponse`) e `TargetsController` (`GET`, `POST`, `PUT`, `DELETE`).
  * **Frontend (`features/targets/`):** Criar `TargetHttpService`, seletor de ano (`p-select`), modal de cadastro e edição (`p-dialog`), tabela (`p-table`) e confirmação de exclusão (`p-confirmDialog` + `p-toast`).
* **Dependências:** `T-01`.
* **Critérios de Aceite:**
  * É possível cadastrar, listar por ano, editar e excluir logicamente uma meta para qualquer um dos 6 indicadores.
  * Tentar cadastrar duas metas ativas para o mesmo indicador no mesmo ano retorna HTTP `409 Conflict` e exibe alerta claro via `p-toast` na interface Angular.
  * **Testes:** Testes unitários no `TargetService` cobrindo bloqueio de duplicidade, rejeição de valores $\le 0$ e permissão de recadastro após exclusão lógica.

---

### T-03: Escala de Discursantes (`Speakers`) e Histórico Automático

* **Objetivo técnico:**
  * **Banco & Backend (`modules/speakers/`):** Criar entidade `Speaker.java` (`name`, `speechDate`, `theme`, `position`) e migração Flyway `V3__create_speakers.sql` com índice em `speech_date`. No `SpeakerRepository`, implementar consulta JPQL ou SQL nativo parametrizado que projeta para cada registro do ano filtrado a data do discurso anterior mais recente (`lastSpeechDate`) e a contagem de discursos daquela pessoa no ano (`countInYear`). Implementar `SpeakerService`, DTOs (`schema/`) e `SpeakersController` (`GET`, `POST`, `PUT`, `DELETE`).
  * **Frontend (`features/speakers/`):** Criar tela com filtro de ano (`p-select`), modal de cadastro (`p-dialog` com `p-datepicker` para Data), modal de edição e `p-table` exibindo `Última Vez` e badge (`p-tag`) de `Vez no Ano`.
* **Dependências:** `T-01`.
* **Critérios de Aceite:**
  * Ao cadastrar um segundo discurso para o mesmo nome no mesmo ano, a coluna `Vez no Ano` atualiza para `2` e `Última Vez` exibe a data do discurso anterior.
  * Ao editar a data ou excluir um discurso, `Última Vez` e `Vez no Ano` são recalculados automaticamente sem inconsistências.
  * **Testes:** Testes unitários/integração validando o cálculo de `lastSpeechDate` e `countInYear` em cenários com múltiplos discursos no mesmo ano e entre anos diferentes.

---

### T-04: Gerador de Convite em PDF para Discursantes

* **Objetivo técnico:**
  * **Backend (`modules/speakers/`):** Criar os arquivos estáticos `src/main/resources/templates/speakers/invitation.html` e `invitation.css` empacotados no JAR pelo Maven. Implementar no `SpeakerService` a leitura do template, sanitização/substituição dos placeholders (`{{nome}}`, `{{data}}`, `{{tema}}`, `{{posicao}}`) e conversão para PDF (via Playwright for Java + Chromium, com timeout, browser instalado e escape HTML dos valores). Expor endpoint `GET /api/speakers/{id}/invitation/pdf` no `SpeakersController`.
  * **Frontend (`features/speakers/`):** Adicionar botão **Gerar Convite** (`p-button`) em cada linha da `p-table` que aciona o download/abertura do PDF gerado.
* **Dependências:** `T-03`.
* **Critérios de Aceite:**
  * Clicar no botão da tabela baixa ou abre um arquivo `.pdf` válido contendo o nome, data formatada (`dd/MM/yyyy`), tema e posição do discursante selecionado.
  * Caracteres especiais ou HTML digitados no campo `Tema` são escapados corretamente antes da renderização.
  * **Testes:** Teste de serviço validando a substituição correta dos 4 placeholders e o retorno de um stream de bytes não vazio com assinatura `%PDF`.

---

### T-05: Frequência Sacramental (`Sacraments`) e Gráficos Comparativos

* **Objetivo técnico:**
  * **Banco & Backend (`modules/sacraments/`):** Criar entidade `Sacrament.java` (incluindo colunas `month`, `year` e propriedades `presents`/`faults` mapeadas como `jsonb` para a Fase 2) e migração Flyway `V4__create_sacraments.sql`. Implementar `SacramentRepository`, `SacramentService` (cálculo de médias mensais e anuais cruzadas com `Target` de `SACRAMENT`), DTOs (`schema/`) e `SacramentsController` (`GET`, `POST`, `PUT`, `DELETE`).
  * **Frontend (`features/sacraments/`):** Criar formulário rápido (`p-datepicker` + `p-inputNumber`), modal de edição (`p-dialog`), tabela (`p-table`) e dois gráficos **Apache ECharts**: (1) **Frequência Diária** com `p-multiSelect` de anos e `p-selectButton` (*Sequencial* vs. *Comparação Ano a Ano*); (2) **Média Mensal** comparando anos selecionados com a média e a linha da meta anual (`markLine`).
* **Dependências:** `T-02`.
* **Critérios de Aceite:**
  * Novo lançamento (`POST`) atualiza imediatamente ambos os gráficos ECharts e a tabela.
  * Clicar em editar na tabela abre o `p-dialog` pré-preenchido e salva via `PUT`, recalculando as médias do mês e do ano.
  * A alternância entre *Modo Sequencial* e *Comparação Ano a Ano* reorganiza o eixo X do gráfico diário sem nova requisição desnecessária.
  * **Testes:** Testes unitários no `SacramentService` validando o cálculo de média mensal/anual com múltiplos anos selecionados.

---

### T-06: Acompanhamento de Batismos (`Baptisms`) e Meta Mensal Dinâmica

* **Objetivo técnico:**
  * **Banco & Backend (`modules/baptisms/`):** Criar migração `V5__create_baptisms.sql`, entidade `Baptism.java` e enum `OrganizationType` (`ELDERES`, `SOCIEDADE_SOCORRO`, `RAPAZES`, `MOCAS`, `PRIMARIA`). Implementar no `BaptismService` o agrupamento por organização, a série mensal/acumulada e o cálculo inteiro da meta mensal dinâmica para o ano corrente:
    $$\text{MetaMensalDinâmica} = \left\lceil \frac{\max(0, \text{MetaAnual} - \text{TotalRealizadoNoAno})}{\text{MesesRestantesNoAno}} \right\rceil$$
  * **Frontend (`features/baptisms/`):** Criar formulário de registro (`Nome`, `Mês/Ano`, `Organização` com `p-select`), card de KPI da meta mensal inteira, gráfico de barras **Apache ECharts** por organização (com filtro), gráfico mês a mês com `p-selectButton` (*Mensal* | *Acumulado*) e `p-table` nominal de batizados.
* **Dependências:** `T-02`.
* **Critérios de Aceite:**
  * A meta mensal dinâmica exibe sempre um **número inteiro** arredondado para cima (ex.: faltam 5 batismos em 2 meses $\rightarrow$ exibe `3`).
  * Quando não houver meta cadastrada para o ano, o painel exibe *"Meta não definida"* sem erros de divisão ou `NaN`.
  * O seletor *Mensal | Acumulado* alterna corretamente entre os valores isolados de cada mês e a soma progressiva até dezembro.
  * **Testes:** Testes unitários cobrindo o cálculo inteiro da meta dinâmica (divisão exata, divisão fracionada, meta já batida e ausência de meta).

---

### T-07: Indicadores de Acompanhamento (`FollowUps`: Participantes, Retornando e Recomendações)

* **Objetivo técnico:**
  * **Banco & Backend (`modules/followups/`):** Criar migração `V6__create_follow_ups.sql`, entidade `FollowUp.java` e enum `FollowUpType` (`PARTICIPATING`, `RETURNING`, `RECOMMENDATION_TOTAL`, `RECOMMENDATION_LIMITED`, `RECOMMENDATION_ENDOWMENT`) com índice único parcial em `(type, year, month) WHERE deleted_at IS NULL`. Implementar `FollowUpRepository`, `FollowUpService` (cálculo de média anual e busca da meta correspondente em `Targets`) e `FollowUpsController`.
  * **Frontend (`features/follow-ups/`):** Criar componente reutilizável de gráfico mensal **Apache ECharts** (com `markLine` da **Meta Anual** e da **Média do Ano**) para as telas de **Membros Participantes** e **Membros Retornando**, e gráfico de barras agrupadas (3 séries por mês) para **Recomendações do Templo**.
* **Dependências:** `T-02`.
* **Critérios de Aceite:**
  * Cada uma das três rotas no menu lateral carrega apenas os registros do seu grupo (`PARTICIPATING`, `RETURNING` ou `RECOMMENDATIONS`).
  * Impedir cadastro duplicado no mesmo mês/ano para o mesmo tipo, orientando o usuário a editar o registro existente.
  * **Testes:** Testes unitários no `FollowUpService` validando a filtragem por grupo, cálculo de média anual e bloqueio de duplicidade mensal.

---

### T-08: Ofertas de Jejum (`Fastings`) e Métricas de Doadores

* **Objetivo técnico:**
  * **Banco & Backend (`modules/fastings/`):** Criar migração `V7__create_fastings.sql` e entidade `Fasting.java` (`collectedValue`, `expenseValue`, `donorsCount`, `firstDonation`, `timesMonth`, `month`, `year`) com índice único parcial em `(year, month) WHERE deleted_at IS NULL`. Implementar no `FastingService` a validação de consistência (`firstDonation <= donorsCount` e `timesMonth <= donorsCount`), a média anual de arrecadação e o cálculo do **Acumulado de Doadores Únicos no Ano**.
  * **Frontend (`features/fastings/`):** Criar formulário mensal completo com `p-inputNumber` (moeda `BRL` e inteiros), 3 cards superiores (*Média Anual*, *Meta Anual* e *Acumulado de Doadores Únicos*), **Gráfico de Linha de Gastos por Mês** e **Gráfico de Arrecadação por Mês** (com `markLine` da meta) em **Apache ECharts**, além da `p-table` consolidada com saldo mensal (`Arrecadado - Gasto`).
* **Dependências:** `T-02`.
* **Critérios de Aceite:**
  * Os gráficos de arrecadação e gastos exibem os valores formatados em moeda (`R$`) nos tooltips e eixos.
  * O sistema bloqueia lançamentos onde doadores de 1ª vez ou recorrentes ultrapassem o total de doadores informado no mês.
  * **Testes:** Testes unitários no `FastingService` validando as regras de contagem de doadores e o cálculo da média anual.

---

### T-09: Painel Inicial (`Dashboard`) com Relógios Dinâmicos por Mês/Ano

* **Objetivo técnico:**
  * **Backend (`modules/dashboard/`):** Implementar `DashboardService` injetando as consultas de leitura dos cinco módulos de origem para os seis indicadores (`TargetRepository`, `SacramentRepository`, `BaptismRepository`, `FollowUpRepository`, `FastingRepository`). Calcular o valor realizado de cada indicador exatamente para o `(year, month)` solicitado e retornar `DashboardGaugesResponse` via `DashboardController` (`GET /api/dashboard/gauges`).
  * **Frontend (`features/dashboard/`):** Criar tela inicial com seletores (`p-select`) de **Mês** e **Ano** (padrão: mês/ano atual), grid de 6 gráficos **Gauge (Relógios)** em **Apache ECharts** (`type: 'gauge'`) e `p-table` consolidada logo abaixo com badges (`p-tag`) e link rápido para cada módulo.
* **Dependências:** `T-02`, `T-05`, `T-06`, `T-07`, `T-08`.
* **Critérios de Aceite:**
  * Trocar o Mês ou o Ano no cabeçalho recalcula todos os 6 relógios e a tabela consolidada a partir dos dados reais gravados nas outras tabelas.
  * Meses sem lançamentos exibem `0` (ou `R$ 0,00`) sem quebrar o componente gráfico, e anos sem meta exibem o estado *"Meta não definida"*.
  * **Testes:** Testes unitários no `DashboardService` simulando um mês completo e validando as 6 fórmulas de apuração (média mensal na Sacramental, contagem mensal em Batismos, valores mensais nos demais módulos).

---

## Roadmap das Próximas Fases (Pós-Estabilização do MVP Local)

Após concluir e validar as 9 fatias verticais acima, a evolução seguirá esta ordem de dependência:

* **T-10 (Fase 2 — Frequência Nominal JSON):** Adicionar formulário/upload de payload JSON de presentes e ausentes na tela de `Sacramental` (`PUT /api/sacraments/{id}/attendance`) persistindo nas colunas `presents` e `faults` (`jsonb`) e exibindo modal (`p-dialog`) de visualização na tabela.
* **T-11 (Fase 2 — Atas de Reunião e Google Drive):** Criar módulo `Meetings` (`text_meetings`), editor estruturado de atas (`p-editor`) por data e tipo de reunião e serviço de exportação para Google Docs/Drive via `DocumentExportService` (interface Java).
* **T-12 (Fase 3 — Chat Analítico com IA e `pgvector`):** Criar serviço de indexação na tabela `embeddings` (`vector(768)`), implementar o módulo `AiChat` integrando a **API do Gemini** com fallback automático para **OpenRouter** e construir a interface de chat no Angular.
* **T-13 (Fase 3 — Mensageria WhatsApp e Autenticação Pré-Deploy):** Implementar módulo `Messaging` para envio de convites de discursantes/avisos via WhatsApp, ativar a entidade `Users` com Spring Security + JWT (`app.auth.enabled=true`), com roles, organização e refresh tokens rotativos conforme Etapa 6 e criar as telas de Login e Cadastro no Angular antes do deploy em nuvem.

---

## Checklist transversal de conclusão (Definition of Done)

- [ ] Entidade encapsulada, DTOs Java records, validações de entrada, serviço transacional, repositório e controller em seus módulos.
- [ ] Migrações SQL correspondentes, validadas no PostgreSQL real; índices únicos parciais e soft delete testados, inclusive recadastro e concorrência.
- [ ] Testes unitários JUnit/Mockito, HTTP MockMvc e integração Testcontainers; `./mvnw verify` aprovado.
- [ ] Contrato HTTP respeita Etapa 5, JSON camelCase, erros padronizados, sem expor entidades ou dados pessoais em logs.
- [ ] Angular integrado, estados de loading/erro/vazio e critérios de aceite da fatia validados.
- [ ] Documentação e OpenAPI atualizados; não ativar integrações futuras nem autenticação em produção sem seus critérios de segurança.

**Próxima execução:** T-01. Inicializar primeiro infraestrutura, Maven e configuração Java, com dados fictícios, e validar a conexão, migração e health check. As tarefas continuam na ordem original. As pendências de negócio registradas no README devem ser decididas antes das respectivas fatias.
