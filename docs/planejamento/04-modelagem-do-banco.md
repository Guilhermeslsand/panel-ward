# Modelagem do Banco de Dados — Sistema de Gestão e Indicadores da Ala (Etapa 4)

> Revisão 2 — baseline Java + Spring Boot | 12/12/2026

## 1. Diagrama Entidade-Relacionamento (DER)

A modelagem abaixo consolida as 9 entidades do sistema no **PostgreSQL 16 + `pgvector`**, contemplando as tabelas ativas do MVP local (Fase 1) e deixando prontas as estruturas de `JSONB`, `vector(768)` e `users` para as Fases 2, 3 e pré-deploy. O template de convite dos discursantes será mantido diretamente como arquivos estáticos HTML/CSS no código-fonte.

```mermaid
erDiagram
    USERS {
        uuid id PK
        varchar name
        varchar email UK
        text password_hash
        timestamptz created_at
        timestamptz updated_at
    }

    TARGETS {
        uuid id PK
        varchar indicator_type
        numeric value
        integer year
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }

    SPEAKERS {
        uuid id PK
        varchar name
        date speech_date
        varchar theme
        integer position
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }

    SACRAMENTS {
        uuid id PK
        date meeting_date
        integer value
        integer month
        integer year
        jsonb presents
        jsonb faults
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }

    BAPTISMS {
        uuid id PK
        varchar person_name
        integer month
        integer year
        varchar organization
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }

    FOLLOW_UPS {
        uuid id PK
        integer value
        integer month
        integer year
        varchar type
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }

    FASTINGS {
        uuid id PK
        numeric collected_value
        numeric expense_value
        integer donors_count
        integer first_donation
        integer times_month
        integer month
        integer year
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }

    TEXT_MEETINGS {
        uuid id PK
        timestamptz meeting_date
        varchar meet_type
        text content
        text google_doc_url
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at
    }

    EMBEDDINGS {
        uuid id PK
        varchar entity_type
        uuid entity_id
        text content
        jsonb metadata
        vector embedding
        timestamptz created_at
    }

    TEXT_MEETINGS ||--o{ EMBEDDINGS : "indexado em (entity_id)"
    SACRAMENTS ||--o{ EMBEDDINGS : "indexado em (entity_id)"
    SPEAKERS ||--o{ EMBEDDINGS : "indexado em (entity_id)"
```

*(Nota sobre cardinalidades: As tabelas de indicadores — `TARGETS`, `SACRAMENTS`, `BAPTISMS`, `FOLLOW_UPS` e `FASTINGS` — relacionam-se logicamente pelas chaves de período `(year, month)` para evitar acoplamento rígido caso uma meta anual seja cadastrada antes ou depois dos lançamentos mensais, permitindo que o módulo `Dashboard` agregue os dados dinamicamente).*

---

## 2. Dicionário de Tabelas (PostgreSQL 16 + `pgvector`)

### A. Tabelas Ativas no MVP (Fase 1)

#### 1. `targets` (Metas Anuais)
Armazena os valores-alvo anuais dos 6 indicadores monitorados na Página Inicial e nos gráficos.

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único da meta |
| `indicator_type` | `varchar(50)` | `NOT NULL` | Enum Java: `SACRAMENT`, `BAPTISM`, `PARTICIPATING_MEMBERS`, `RETURNING_MEMBERS`, `RECOMMENDATIONS`, `FASTING` |
| `value` | `numeric(12,2)` | `NOT NULL CHECK (value > 0)` | Valor da meta (suporta contagens inteiras e valores monetários do Jejum) |
| `year` | `integer` | `NOT NULL` | Ano de vigência da meta (ex.: `2026`) |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de criação |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |
| `deleted_at` | `timestamptz` | `NULL` | Controle de exclusão lógica (*soft delete*) |

* **Restrição Única:** Índice único parcial em `(indicator_type, year) WHERE deleted_at IS NULL` (impede duas metas ativas para o mesmo indicador no mesmo ano).

#### 2. `speakers` (Discursantes)
Registra o histórico e a escala de discursantes da Ala.

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único do registro |
| `name` | `varchar(150)` | `NOT NULL` | Nome completo do discursante |
| `speech_date` | `date` | `NOT NULL` | Data agendada/realizada do discurso |
| `theme` | `varchar(255)` | `NOT NULL` | Tema designado |
| `position` | `integer` | `NOT NULL` | Ordem/posição na reunião (ex.: `1` = 1º Orador, `2` = 2º Orador, `3` = Jovem) |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de criação |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |
| `deleted_at` | `timestamptz` | `NULL` | Controle de exclusão lógica |

*(Notas: Os campos `ultima_vez` e `vez_no_ano` exibidos na listagem são calculados dinamicamente via consulta JPQL ou SQL nativo parametrizado no `SpeakerRepository`. O template do convite fica versionado diretamente como arquivos estáticos HTML/CSS no código-fonte).*

#### 3. `sacraments` (Frequência Sacramental)
Armazena a frequência semanal e reserva as colunas `JSONB` para a Fase 2.

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único da reunião |
| `meeting_date` | `date` | `NOT NULL` | Data da reunião sacramental |
| `value` | `integer` | `NOT NULL CHECK (value >= 0)` | Total de presentes na reunião |
| `month` | `integer` | `NOT NULL CHECK (month BETWEEN 1 AND 12)` | Mês extraído de `meeting_date` para facilitar agrupamentos |
| `year` | `integer` | `NOT NULL` | Ano extraído de `meeting_date` |
| `presents` | `jsonb` | `NULL` | *(Fase 2)* Lista estruturada de membros presentes |
| `faults` | `jsonb` | `NULL` | *(Fase 2)* Lista estruturada de membros ausentes |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de criação |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |
| `deleted_at` | `timestamptz` | `NULL` | Controle de exclusão lógica |

#### 4. `baptisms` (Batismos)
Armazena nominalmente cada batismo realizado por mês, ano e organização.

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único do batismo |
| `person_name` | `varchar(150)` | `NOT NULL` | Nome da pessoa batizada |
| `month` | `integer` | `NOT NULL CHECK (month BETWEEN 1 AND 12)` | Mês do batismo |
| `year` | `integer` | `NOT NULL` | Ano do batismo |
| `organization` | `varchar(50)` | `NOT NULL` | Enum Java: `ELDERES`, `SOCIEDADE_SOCORRO`, `RAPAZES`, `MOCAS`, `PRIMARIA` |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de criação |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |
| `deleted_at` | `timestamptz` | `NULL` | Controle de exclusão lógica |

#### 5. `follow_ups` (Membros Participantes, Retornando e Recomendações)
Centraliza os indicadores mensais de acompanhamento.

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único do lançamento |
| `value` | `integer` | `NOT NULL CHECK (value >= 0)` | Quantidade registrada no mês |
| `month` | `integer` | `NOT NULL CHECK (month BETWEEN 1 AND 12)` | Mês de referência |
| `year` | `integer` | `NOT NULL` | Ano de referência |
| `type` | `varchar(50)` | `NOT NULL` | Enum Java: `PARTICIPATING`, `RETURNING`, `RECOMMENDATION_TOTAL`, `RECOMMENDATION_LIMITED`, `RECOMMENDATION_ENDOWMENT` |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de criação |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |
| `deleted_at` | `timestamptz` | `NULL` | Controle de exclusão lógica |

* **Restrição Única:** Índice único parcial em `(type, year, month) WHERE deleted_at IS NULL` (evita duplicidade do mesmo indicador no mesmo mês/ano).

#### 6. `fastings` (Ofertas de Jejum)
Armazena os dados financeiros e de participação de doadores do jejum mensal.

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único do fechamento mensal |
| `collected_value` | `numeric(12,2)` | `NOT NULL CHECK (collected_value >= 0)` | Valor total arrecadado no mês |
| `expense_value` | `numeric(12,2)` | `NOT NULL CHECK (expense_value >= 0)` | Valor total gasto no mês |
| `donors_count` | `integer` | `NOT NULL CHECK (donors_count >= 0)` | Quantidade total de doadores no mês |
| `first_donation` | `integer` | `NOT NULL CHECK (first_donation >= 0)` | Doadores que contribuíram pela primeira vez no mês |
| `times_month` | `integer` | `NOT NULL CHECK (times_month >= 0)` | Quantidade de pessoas que doaram em todos os meses do período |
| `month` | `integer` | `NOT NULL CHECK (month BETWEEN 1 AND 12)` | Mês de referência |
| `year` | `integer` | `NOT NULL` | Ano de referência |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de criação |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |
| `deleted_at` | `timestamptz` | `NULL` | Controle de exclusão lógica |

* **Restrição Única:** Índice único parcial em `(year, month) WHERE deleted_at IS NULL`.

---

### B. Tabelas Preparadas para Fases Futuras (Fases 2, 3 e Pré-Deploy)

#### 7. `text_meetings` (Atas de Reunião — Fase 2)

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único da ata |
| `meeting_date` | `timestamptz` | `NOT NULL` | Data e hora da reunião |
| `meet_type` | `varchar(80)` | `NOT NULL` | Tipo da reunião (Conselho da Ala, Bispado, etc.) |
| `content` | `text` | `NOT NULL` | Conteúdo estruturado da ata |
| `google_doc_url` | `text` | `NULL` | Link do documento exportado no Google Drive |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de criação |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |
| `deleted_at` | `timestamptz` | `NULL` | Controle de exclusão lógica |

#### 8. `embeddings` (Busca Vetorial para Chat IA — Fase 3)

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único do chunk vetorial |
| `entity_type` | `varchar(50)` | `NOT NULL` | Origem do dado (`TextMeeting`, `Sacrament`, `Speaker`) |
| `entity_id` | `uuid` | `NOT NULL` | ID do registro original na respectiva tabela |
| `content` | `text` | `NOT NULL` | Trecho textual vetorizado |
| `metadata` | `jsonb` | `NULL` | Filtros auxiliares (ano, mês, tipo de reunião) |
| `embedding` | `vector(768)` | `NOT NULL` | Vetor de 768 dimensões (`pgvector` / Gemini Embedding) |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de indexação |

#### 9. `users` (Autenticação — Pré-Deploy)

| Coluna | Tipo PostgreSQL | Restrições | Descrição |
| :--- | :--- | :--- | :--- |
| `id` | `uuid` | `PRIMARY KEY DEFAULT gen_random_uuid()` | Identificador único do usuário |
| `name` | `varchar(150)` | `NOT NULL` | Nome do usuário |
| `email` | `varchar(180)` | `NOT NULL UNIQUE` | E-mail de login |
| `password_hash` | `text` | `NOT NULL` | Hash seguro da senha |
| `created_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data de cadastro |
| `updated_at` | `timestamptz` | `NOT NULL DEFAULT now()` | Data da última atualização |

---

## 3. Performance, Índices e Ciclo de Vida

### Estratégia de Índices
* **Índices Compostos de Período:**
  * `idx_sacraments_year_month` em `sacraments (year, month)`
  * `idx_baptisms_year_month_org` em `baptisms (year, month, organization)`
  * `idx_follow_ups_type_year_month` em `follow_ups (type, year, month)`
  * `idx_fastings_year_month` em `fastings (year, month)`
  * `idx_speakers_speech_date` em `speakers (speech_date)` (acelera o cálculo de `ultima_vez` e `vez_no_ano`)
* **Índices para Fases Futuras (JSONB e Vetores):**
  * `idx_embeddings_hnsw` usando **HNSW** (`CREATE INDEX ON embeddings USING hnsw (embedding vector_cosine_ops);`) para busca semântica rápida por similaridade de cosseno na Fase 3.
  * `idx_embeddings_metadata_gin` usando **GIN** em `embeddings (metadata)` para pré-filtrar vetores por ano ou tipo de reunião.

### Exclusão Lógica (`Soft Delete`)
* Todas as tabelas operacionais (`targets`, `speakers`, `sacraments`, `baptisms`, `follow_ups`, `fastings` e `text_meetings`) utilizam a coluna `deleted_at`.
* No Hibernate, aplicar `@SQLRestriction("deleted_at IS NULL")` às entidades operacionais. O serviço realiza exclusão lógica com `markDeleted(Instant now)` em transação, sem invocar `delete`/`deleteById` do Spring Data. Consultas nativas precisam incluir `deleted_at IS NULL` explicitamente.
* Atualizar `updated_at` por Spring Data JPA Auditing (`@CreatedDate`, `@LastModifiedDate`, `@EnableJpaAuditing`) ou métodos de domínio; escolher auditing como padrão e garantir a atualização em exclusões lógicas. Testar as operações em banco real.
* A unicidade parcial é garantida pelo banco; uma verificação prévia no serviço melhora a mensagem, mas não substitui a constraint em operações concorrentes.

### Versionamento e Migrações (Flyway)

Scripts em `backend/src/main/resources/db/migration/`, executados em ordem pelo Flyway no startup local e por etapa controlada no pré-deploy. Proposta alinhada ao fatiamento vertical:

| Script | Responsabilidade |
| --- | --- |
| `V1__enable_vector_and_future_tables.sql` | `CREATE EXTENSION IF NOT EXISTS vector;`, `users`, `text_meetings`, `embeddings` e índices futuros |
| `V2__create_targets.sql` | Metas e índice único parcial |
| `V3__create_speakers.sql` | Discursantes e índice de data |
| `V4__create_sacraments.sql` | Frequência e colunas JSONB |
| `V5__create_baptisms.sql` | Batismos e índice de período/organização |
| `V6__create_follow_ups.sql` | Acompanhamentos e índice único parcial |
| `V7__create_fastings.sql` | Jejum e índice único parcial |

Não editar scripts já aplicados. Criar nova migração para alterações. A tabela `flyway_schema_history` mantém o histórico técnico. Dashboard não requer tabela. Exemplo de constraint operacional:

```sql
CREATE UNIQUE INDEX uq_targets_active_indicator_year
ON targets (indicator_type, year)
WHERE deleted_at IS NULL;
```

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
  flyway:
    enabled: true
```

No diretório `backend/`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` aplica as migrações; `./mvnw verify` deve executar testes com PostgreSQL descartável e validar os mapeamentos. Flyway valida checksums, não detecta sozinho divergências de entidades ou todos os índices/constraints; cobrir estes por testes.

## 4. Mapeamento PostgreSQL → Java / JPA

| PostgreSQL | Java | Mapeamento |
| --- | --- | --- |
| `uuid` | `UUID` | `@Id`, `@GeneratedValue(strategy = GenerationType.UUID)`; default SQL preservado para inserts externos |
| `varchar`, `text` | `String` | `@Column` com nome, comprimento e nulabilidade coerentes |
| `integer` | `Integer`/`int` | DTOs usam wrappers quando a ausência precisa ser validada |
| `numeric(12,2)` | `BigDecimal` | `@Column(precision = 12, scale = 2)`; não usar double para dinheiro |
| `date` | `LocalDate` | Data civil sem timezone |
| `timestamptz` | `Instant` | Instante em UTC; competência de negócio em `America/Sao_Paulo` |
| `varchar` (enum) | enum Java | `@Enumerated(EnumType.STRING)`; preservar valores da API |
| `jsonb` | `List`/`Map` tipados conforme contrato | `@JdbcTypeCode(SqlTypes.JSON)`, `@Column(columnDefinition = "jsonb")` |
| `vector(768)` | `float[]` (Fase 3) | Hibernate Vector (`org.hibernate.orm:hibernate-vector`, versão alinhada ao ORM), `@JdbcTypeCode(SqlTypes.VECTOR)` e dimensão 768; validar com pgvector real |

* `month` e `year` em `Sacrament` são derivados de `meetingDate` no domínio em criação e edição, nunca recebidos do cliente.
* Campos em Java usam camelCase; colunas SQL permanecem snake_case. Usar `@Table`/`@Column` explícitos onde necessário.
* As associações polimórficas de `embeddings.entity_type/entity_id` são lógicas, sem FK que aponte simultaneamente a várias tabelas. A Fase 3 deve remover/reindexar embeddings ao modificar ou excluir sua origem.
* O schema futuro de usuários é preparatório. Roles, organização e armazenamento de refresh tokens exigem novas migrações antes de ativar autenticação; ver Etapa 6.
* A definição de doadores únicos, a identidade de discursantes por nome e as demais regras ainda ambíguas estão no README. Nenhuma tabela de negócio foi removida ou renomeada nesta revisão.
