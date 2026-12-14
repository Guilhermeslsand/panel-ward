# Arquitetura e Stack Tecnológica — Sistema de Gestão e Indicadores da Ala (Etapa 3)

> Revisão 2 — baseline Java + Spring Boot | 12/12/2026

## 1. Diagrama de Arquitetura (Modular por Domínio)

A arquitetura organiza o backend em Java por módulos de domínio autocontidos (*Modular Monolith*), espelhando a estrutura de `features` do frontend em Angular e utilizando o **PostgreSQL 16 + `pgvector`** como banco de dados único para dados relacionais, colunas `JSONB` e vetores de embeddings.

```mermaid
flowchart TB
    subgraph Frontend["Frontend — Angular (TypeScript)"]
        FE_FEAT["features/<br/>• dashboard (Relógios Mensais)<br/>• targets (Metas Anuais)<br/>• speakers (Discursantes)<br/>• sacraments • baptisms<br/>• follow-ups • fastings"]
        FE_CORE["core/ & shared/<br/>HttpClient Services, Signals & Apache ECharts"]
        FE_FEAT --> FE_CORE
    end

    subgraph Backend["Backend — Java + Spring Boot (Spring MVC) (Arquitetura por Domínio)"]
        direction TB
        subgraph DomainModule["Estrutura Padrão de Cada Módulo (Targets, Speakers, Sacraments, Baptisms, FollowUps, Fastings)"]
            CTRL["Controller<br/>(Rotas HTTP, Validação de Entrada e Status Codes)"]
            SCH["Schemas / DTOs<br/>(Java records imutáveis de request/response)"]
            SVC["Service<br/>(Regras de Negócio, Cálculos e Orquestração)"]
            REPO["Repository<br/>(Consultas Spring Data JPA / JPQL / SQL)"]
            ENT["Entity<br/>(Estado Protegido e Métodos de Domínio)"]

            CTRL <--> SCH
            CTRL --> SVC
            SVC <--> SCH
            SVC --> REPO
            SVC --> ENT
            REPO <--> ENT
        end

        DASH["Módulo Dashboard<br/>(Agrega consultas de leitura para os 6 indicadores<br/>para os Relógios por Mês/Ano)"]
        SHARED_DB["Shared / Persistence<br/>Hibernate / EntityManager + Flyway + JSONB/Vector"]

        DASH --> REPO
        REPO --> SHARED_DB
    end

    subgraph Database["Banco de Dados (Docker Local)"]
        PG[("PostgreSQL 16 + pgvector<br/>• Tabelas Relacionais<br/>• Colunas JSONB (Presenças/Metadados)<br/>• Tabela Embeddings vector(768)")]
    end

    subgraph FutureModules["Módulos Futuros (Fases 2 e 3)"]
        MOD_MEET["Meetings (Atas + Google Drive)"]
        MOD_CHAT["AiChat (Gemini + Fallback OpenRouter)"]
        MOD_WPP["Messaging (WhatsApp)"]
    end

    FE_CORE <-->|"REST / JSON"| CTRL
    SHARED_DB <-->|"PostgreSQL JDBC / SQL"| PG
    FutureModules -.-> SHARED_DB
```

---

## 2. Stack Tecnológica Recomendada

| Camada | Tecnologia escolhida | Justificativa |
| :--- | :--- | :--- |
| **Backend** | **Java 21 LTS + Spring Boot 4.1.x + Spring MVC** | API REST síncrona, tipagem forte, DI por construtor e ecossistema Jakarta. Fixar o patch estável e compatível no setup. |
| **Build** | Maven + Maven Wrapper | Dependências gerenciadas pelo BOM do Spring Boot, build reproduzível e integração com CI. |
| **Persistência** | Spring Data JPA + Hibernate ORM + PostgreSQL JDBC + HikariCP | Repositórios tipados, JPQL, projeções e transações. SQL nativo parametrizado quando necessário. |
| **Migrações** | Flyway (`spring-boot-starter-flyway` + `flyway-database-postgresql`) | SQL versionado, incluindo extensão vector, índices parciais e constraints PostgreSQL. |
| **Banco** | PostgreSQL 16 (`pgvector/pgvector:pg16`) | Dados relacionais, JSONB e busca vetorial futura. |
| **JSON e validação** | Jackson (gerenciado pelo Boot) + Jakarta Bean Validation | DTOs `record`, camelCase, validação declarativa e `ProblemDetail`. |
| **Frontend** | Angular (v18+) + TypeScript | Features, Standalone Components e Signals preservados. |
| **UI e gráficos** | PrimeNG + Apache ECharts (`ngx-echarts`) | Padronização conforme o backlog original; Angular Material era uma alternativa na arquitetura. |
| **OpenAPI** | springdoc-openapi 3.x (`springdoc-openapi-starter-webmvc-ui`) + Swagger UI | OpenAPI e interface para testes manuais, preservando a API contratada. |
| **PDF** | Playwright for Java + Chromium | Renderização do HTML/CSS versionado, com dependências do navegador provisionadas no container. |
| **Testes** | JUnit Jupiter, Mockito, MockMvc, Testcontainers (PostgreSQL/pgvector) | Testes de domínio, HTTP e integração com o banco real. |
| **Segurança** | Spring Security + OAuth2 Resource Server/JWT (pré-deploy), Bucket4j para rate limiting | Controle de acesso, autenticação e limitação de requisições. |
| **Observabilidade** | SLF4J, Logback, Spring Boot Actuator e Micrometer | Logs estruturados, health checks e métricas. |

Referências para a baseline: [Spring Boot](https://docs.spring.io/spring-boot/system-requirements.html), [springdoc](https://springdoc.org/), [Flyway no Spring Boot](https://docs.spring.io/spring-boot/how-to/data-initialization.html).

---

## 3. Estrutura de Pastas e Responsabilidades

### Estrutura Completa do Projeto

```text
ProjetoAla/
├── docker-compose.yml
├── .env.example
├── .gitignore
├── backend/
│   ├── pom.xml
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── .mvn/wrapper/
│   ├── Dockerfile
│   └── src/
│       ├── main/
│       │   ├── java/br/com/projetoala/
│       │   │   ├── ProjetoAlaApplication.java
│       │   │   ├── shared/
│       │   │   │   ├── config/             # CORS, Clock, OpenAPI
│       │   │   │   ├── exception/          # GlobalExceptionHandler
│       │   │   │   ├── persistence/        # AuditableEntity, SoftDeletableEntity
│       │   │   │   ├── security/           # SecurityConfig, JWT (pré-deploy)
│       │   │   │   └── observability/      # CorrelationIdFilter
│       │   │   └── modules/
│       │   │       ├── targets/
│       │   │       │   ├── controller/     # TargetsController.java
│       │   │       │   ├── service/        # TargetService.java
│       │   │       │   ├── repository/     # TargetRepository.java
│       │   │       │   ├── schema/         # CreateTargetRequest.java, TargetResponse.java
│       │   │       │   └── entity/         # Target.java, TargetType.java
│       │   │       ├── speakers/           # mesmas camadas + InvitationPdfRenderer
│       │   │       ├── sacraments/
│       │   │       ├── baptisms/
│       │   │       ├── followups/
│       │   │       ├── fastings/
│       │   │       ├── dashboard/          # controller/, service/, schema/; sem tabela própria
│       │   │       └── users/              # preparado para o pré-deploy
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-local.yml
│       │       ├── application-staging.yml
│       │       ├── application-prod.yml
│       │       ├── db/migration/           # scripts SQL Flyway
│       │       └── templates/speakers/     # invitation.html e invitation.css
│       └── test/java/br/com/projetoala/   # estrutura de módulos espelhada
└── frontend/
    └── projeto-ala-web/
        └── src/app/
            ├── core/
            ├── shared/
            └── features/
                ├── dashboard/
                ├── targets/
                ├── speakers/
                ├── sacraments/
                ├── baptisms/
                ├── follow-ups/
                └── fastings/
```

### Papel de Cada Camada Dentro de um Módulo Java

1. **Entity (`entity/`):** classe `@Entity` JPA com atributos privados, construtor sem argumentos protegido e métodos de domínio (ex.: `changeValue`, `changeDate`). Não expor setters genéricos nem serializar entidades como resposta HTTP.
2. **Schemas (`schema/`):** Java records imutáveis para requests/responses, validados com Jakarta Bean Validation (`@NotNull`, `@NotBlank`, `@Positive`, `@Min`, `@Max`) e `@Valid` no controller.
3. **Repository (`repository/`):** interfaces Spring Data, normalmente `JpaRepository<Entity, UUID>`, consultas derivadas, JPQL ou SQL nativo parametrizado. Não contém regra de negócio. Soft delete explícito, conforme Etapa 4.
4. **Service (`service/`):** `@Service` com DI por construtor, regras de negócio, conversão de entidades/DTOs e `@Transactional` para escrita; `@Transactional(readOnly = true)` para consultas. Usar projeções para agregações.
5. **Controller (`controller/`):** `@RestController`, `@RequestMapping`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `ResponseEntity` e `@Valid`. Erros centralizados com `@RestControllerAdvice` e `ProblemDetail`.

**Dependências:** Controller → Service → Repository → Entity. Dashboard agrega consultas de leitura dos módulos, sem alterar seus dados. Cada módulo é proprietário de suas regras e tabelas. Injetar interfaces quando houver uma fronteira real (repositório, PDF, integração externa), sem duplicar classes de serviço desnecessariamente.

**Exemplo de DTO (arquivo `UpsertSacramentRequest.java`):**

```java
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;

public record UpsertSacramentRequest(
    @NotNull LocalDate meetingDate,
    @NotNull @PositiveOrZero Integer value
) {}
```

**Princípios SOLID:** responsabilidade única por camada, composição e interfaces pequenas nas fronteiras, inversão de dependência nas integrações, entidades encapsuladas. Monólito modular com um único processo e banco; sem microserviços no MVP.

---

## 4. ADRs (Architecture Decision Records)

### ADR-001: PostgreSQL 16 com `JSONB` e `pgvector` como Banco Único
* **Contexto:** O sistema exige armazenamento relacional (metas e indicadores), listas semi-estruturadas em JSON (presentes e ausentes na reunião sacramental) e vetores de 768 dimensões (`vector(768)`) para busca semântica no chat de IA na Fase 3.
* **Decisão:** Adotar a imagem Docker `pgvector/pgvector:pg16` combinada com **Spring Data JPA + Hibernate + PostgreSQL JDBC + Flyway**.
* **Consequências / Trade-offs:**
  * *Positivo:* Centraliza dados estruturados, documentos `jsonb` e busca vetorial em um único banco transacional local, simplificando backups e consultas cruzadas.
  * *Trade-off:* Requer configuração inicial da extensão `vector` na primeira migração do Flyway e mapeamento explícito das colunas `jsonb`.

### ADR-002: Arquitetura Modular por Domínio em Java com Autenticação Postergada
* **Contexto:** O backend adotará Java e Spring Boot; optou-se por organizar o backend em módulos de domínio (`Controller`, `Service`, `Repository`, `Schemas`, `Entity`), espelhando as `features` do Angular e deixando o fluxo de autenticação para o pré-deploy.
* **Decisão:** Estruturar a Web API em pastas de módulos dentro de `modules/`, usando component scanning do Spring e injeção por construtor. O módulo `Dashboard` atua como agregador de leitura para alimentar os relógios mensais da Página Inicial. A tabela `users` será criada no schema, mas com `SecurityFilterChain` permitindo acesso apenas no perfil local isolado.
* **Consequências / Trade-offs:**
  * *Positivo:* Alta coesão e facilidade de manutenção — cada domínio reúne tudo o que precisa em sua própria pasta, facilitando o aprendizado de Java, JPA e JPQL.
  * *Trade-off:* Deve-se manter a disciplina de não permitir que o `Service` de um domínio altere diretamente a `Entity` de outro domínio, restringindo o cruzamento entre módulos a consultas de leitura via interfaces de consulta dos módulos.

### ADR-003: Preparação de Extensibilidade para IA, Google Drive e WhatsApp
* **Contexto:** As fases seguintes incluirão exportação de atas para Google Docs/Drive, chat analítico com Gemini API (e fallback via OpenRouter) e mensageria via WhatsApp.
* **Decisão:** Prever a tabela `Embedding` (`vector(768)` + `metadata JSONB`) e as colunas `presents`/`faults` (`JSONB`) na modelagem do banco desde o início, mas implementar os módulos `Meetings`, `AiChat` e `Messaging` apenas nas Fases 2 e 3.
* **Consequências / Trade-offs:**
  * *Positivo:* Garante que o banco de dados não precise passar por refatorações estruturais ao evoluir do MVP local para as funcionalidades de IA e automação.
  * *Trade-off:* Algumas colunas JSON e a tabela de embeddings permanecerão ociosas durante a Fase 1.

---

### ADR-004: Flyway como fonte de verdade do schema

* **Decisão:** usar scripts SQL versionados, `spring.jpa.hibernate.ddl-auto=validate` e `spring.jpa.open-in-view=false`. O Hibernate não cria nem altera tabelas automaticamente.
* **Consequências:** controle explícito dos tipos e índices específicos do PostgreSQL; cada alteração de entidade precisa de migração correspondente. Testes de integração validam o schema do zero.

### ADR-005: Baseline Java e execução síncrona

* **Decisão:** Java 21 LTS, Spring Boot 4.1.x, Maven Wrapper, Spring MVC e JDBC/JPA bloqueantes. Fixar versões compatíveis no `pom.xml` ao iniciar T-01; sem WebFlux, Lombok ou mensageria obrigatória no MVP.
* **Consequências:** simplicidade operacional e transações convencionais. Integrações externas futuras ficam isoladas por interfaces. A renderização de PDF terá timeout e limite de concorrência.
