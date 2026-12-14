# Arquitetura e Stack Tecnológica — Sistema de Gestão e Indicadores da Ala (Etapa 3)

## 1. Diagrama de Arquitetura (Modular por Domínio)

A arquitetura organiza o backend em C# por módulos de domínio autocontidos (*Modular Monolith*), espelhando a estrutura de `features` do frontend em Angular e utilizando o **PostgreSQL 16 + `pgvector`** como banco de dados único para dados relacionais, colunas `JSONB` e vetores de embeddings.

```mermaid
flowchart TB
    subgraph Frontend["Frontend — Angular (TypeScript)"]
        FE_FEAT["features/<br/>• dashboard (Relógios Mensais)<br/>• targets (Metas Anuais)<br/>• speakers (Discursantes)<br/>• sacraments • baptisms<br/>• follow-ups • fastings"]
        FE_CORE["core/ & shared/<br/>HttpClient Services, Signals & Apache ECharts"]
        FE_FEAT --> FE_CORE
    end

    subgraph Backend["Backend — C# ASP.NET Core Web API (Arquitetura por Domínio)"]
        direction TB
        subgraph DomainModule["Estrutura Padrão de Cada Módulo (Targets, Speakers, Sacraments, Baptisms, FollowUps, Fastings)"]
            CTRL["Controller<br/>(Rotas HTTP, Validação de Entrada e Status Codes)"]
            SCH["Schemas / DTOs<br/>(Records Imutáveis de Request/Response)"]
            SVC["Service<br/>(Regras de Negócio, Cálculos e Orquestração)"]
            REPO["Repository<br/>(Consultas EF Core / LINQ Isoladas)"]
            ENT["Entity<br/>(Estado Protegido e Métodos de Domínio)"]

            CTRL <--> SCH
            CTRL --> SVC
            SVC <--> SCH
            SVC --> REPO
            SVC --> ENT
            REPO <--> ENT
        end

        DASH["Módulo Dashboard<br/>(Agrega Repositories dos 6 Domínios<br/>para os Relógios por Mês/Ano)"]
        SHARED_DB["Shared / Persistence<br/>AppDbContext + Migrations + Mapeamento JSONB/Vector"]

        DASH --> REPO
        REPO --> SHARED_DB
    end

    subgraph Database["Banco de Dados (Docker Local)"]
        PG[("PostgreSQL 16 + pgvector<br/>• Tabelas Relacionais<br/>• Colunas JSONB (Presenças/Metadados)<br/>• Tabela Embedding vector(768)")]
    end

    subgraph FutureModules["Módulos Futuros (Fases 2 e 3)"]
        MOD_MEET["Meetings (Atas + Google Drive)"]
        MOD_CHAT["AiChat (Gemini + Fallback OpenRouter)"]
        MOD_WPP["Messaging (WhatsApp)"]
    end

    FE_CORE <-->|"REST / JSON"| CTRL
    SHARED_DB <-->|"Npgsql / SQL"| PG
    FutureModules -.-> SHARED_DB
```

---

## 2. Stack Tecnológica Recomendada

| Camada | Tecnologia Escolhida | Justificativa Técnica e de Aprendizado |
| :--- | :--- | :--- |
| **Backend & Linguagem** | **C# (.NET 8 LTS ou .NET 9) + ASP.NET Core Web API** | Ecossistema moderno, fortemente tipado e com injeção de dependência nativa. Ideal para aprender boas práticas de orientação a objetos, encapsulamento de entidades e construção de APIs REST. |
| **ORM & Acesso a Dados** | **Entity Framework Core + Npgsql + Pgvector.EntityFrameworkCore** | Permite modelar as entidades diretamente em C# (*Code-First*) com geração automática de migrações. O driver **Npgsql** mapeia propriedades nativamente para `jsonb` e suporta o tipo `Vector(768)` para os embeddings futuros. |
| **Banco de Dados** | **PostgreSQL 16 (`pgvector/pgvector:pg16` via Docker)** | Unifica em um único banco local os dados relacionais (metas e indicadores), documentos semi-estruturados (`jsonb` para listas de presentes/ausentes da Sacramental) e busca vetorial (`pgvector`) para o chat de IA. |
| **Frontend** | **Angular (v18+) + TypeScript** | Arquitetura modular por `features` que espelha os domínios do backend C#. O uso de **Signals** simplifica a atualização reativa dos gráficos e medidores ao alternar filtros de mês e ano. |
| **UI & Gráficos** | **Angular Material (ou PrimeNG) + Apache ECharts (`ngx-echarts`)** | Acelera a construção de tabelas, modais de edição (Sacramental/Convites) e formulários. O **Apache ECharts** oferece suporte nativo a gráficos de **Gauge (relógios)** para a página inicial, além de séries comparativas de linhas e barras. |
| **Documentação e Testes** | **Swagger / Scalar (OpenAPI)** | Integrado ao ASP.NET Core para testar endpoints `POST`, `GET`, `PUT` e `DELETE` diretamente no navegador durante o desenvolvimento do backend. |

---

## 3. Estrutura de Pastas e Responsabilidades

### Estrutura Completa do Projeto

```text
ProjetoAla/
├── docker-compose.yml                  # Container PostgreSQL 16 + pgvector
├── backend/
│   └── ProjetoAla.Api/
│       ├── Program.cs                  # Injeção de dependência (AddScoped), CORS e Swagger/Scalar
│       ├── Shared/
│       │   └── Persistence/
│       │       ├── AppDbContext.cs     # DbSets e mapeamento de tabelas, JSONB e Vector(768)
│       │       └── Migrations/         # Histórico versionado do schema (EF Core)
│       └── Modules/
│           ├── Targets/                # Metas Anuais
│           │   ├── Controllers/        # TargetsController.cs
│           │   ├── Services/           # TargetService.cs
│           │   ├── Repositories/       # ITargetRepository.cs, TargetRepository.cs
│           │   ├── Schemas/            # CreateTargetRequest.cs, TargetResponse.cs
│           │   └── Entities/           # Target.cs, TargetType.cs (Enum)
│           ├── Speakers/               # Discursantes + Template de Convite
│           │   ├── Controllers/
│           │   ├── Services/           # Cálculo de ultima_vez, vez_no_ano e render do convite
│           │   ├── Repositories/
│           │   ├── Schemas/
│           │   └── Entities/           # Speaker.cs, InvitationTemplate.cs
│           ├── Sacraments/             # Frequência Sacramental (inclui campos JSONB futuros)
│           ├── Baptisms/               # Batismos (cálculo inteiro da meta mensal dinâmica)
│           ├── FollowUps/              # Membros Participantes, Retornando e Recomendações
│           ├── Fastings/               # Ofertas de Jejum
│           ├── Dashboard/              # Agregação dos 6 medidores por Mês/Ano
│           │   ├── Controllers/        # DashboardController.cs
│           │   ├── Services/           # DashboardService.cs (lê os repositories dos módulos)
│           │   └── Schemas/            # MonthlyGaugeResponse.cs
│           └── Users/                  # Estrutura pronta (Ativada apenas antes do deploy)
└── frontend/
    └── projeto-ala-web/
        └── src/app/
            ├── core/                   # Interceptors, modelos globais e configuração da API
            ├── shared/                 # Componentes de gráficos (Gauges, Linhas, Barras) e modais
            └── features/
                ├── dashboard/
                ├── targets/
                ├── speakers/
                ├── sacraments/
                ├── baptisms/
                ├── follow-ups/
                └── fastings/
```

### Papel de Cada Camada Dentro de um Módulo C#

1. **Entity (`Entities/`):** Representa a tabela no banco e controla suas mudanças de estado. Utiliza propriedades com `private set` e métodos explícitos de domínio (ex.: `ChangeValue(int newValue)`, `ChangeDate(DateOnly newDate)`) para garantir consistência.
2. **Schemas (`Schemas/`):** Implementados com **`record` do C#** (ex.: `public record CreateSacramentRequest(DateOnly Date, int Value);`), servindo como contratos imutáveis de entrada e saída da API com validação via `DataAnnotations`.
3. **Repository (`Repositories/`):** Isola o `AppDbContext` e as queries LINQ (`GetByYearAsync`, `GetByMonthAndYearAsync`, `AddAsync`, `UpdateAsync`, `DeleteAsync`), mantendo o EF Core encapsulado.
4. **Service (`Services/`):** Contém as regras de negócio — valida duplicidades, executa cálculos específicos (como a meta mensal inteira de batismos e histórico de discursantes) e faz o mapeamento entre `Entity` e `Schema`.
5. **Controller (`Controllers/`):** Camada HTTP enxuta (`[ApiController]`), responsável apenas por expor as rotas, receber os `Schemas`, acionar o `Service` e retornar os status HTTP adequados (`200`, `201`, `400`, `404`).

---

## 4. ADRs (Architecture Decision Records)

### ADR-001: PostgreSQL 16 com `JSONB` e `pgvector` como Banco Único
* **Contexto:** O sistema exige armazenamento relacional (metas e indicadores), listas semi-estruturadas em JSON (presentes e ausentes na reunião sacramental) e vetores de 768 dimensões (`vector(768)`) para busca semântica no chat de IA na Fase 3.
* **Decisão:** Adotar a imagem Docker `pgvector/pgvector:pg16` combinada com **EF Core + Npgsql + Pgvector.EntityFrameworkCore**.
* **Consequências / Trade-offs:**
  * *Positivo:* Centraliza dados estruturados, documentos `jsonb` e busca vetorial em um único banco transacional local, simplificando backups e consultas cruzadas.
  * *Trade-off:* Requer configuração inicial da extensão `vector` na primeira migração do EF Core e mapeamento explícito das colunas `jsonb`.

### ADR-002: Arquitetura Modular por Domínio no C# com Autenticação Postergada
* **Contexto:** O desenvolvedor está aprendendo C# e optou por organizar o backend em módulos de domínio (`Controller`, `Service`, `Repository`, `Schemas`, `Entity`), espelhando as `features` do Angular e deixando o fluxo de autenticação para o pré-deploy.
* **Decisão:** Estruturar a Web API em pastas de módulos dentro de `Modules/`, registrando suas interfaces de repositório e serviço no contêiner nativo de DI do .NET. O módulo `Dashboard` atua como agregador de leitura para alimentar os relógios mensais da Página Inicial. A entidade `User` será criada no schema, mas sem ativar `[Authorize]` durante o desenvolvimento local.
* **Consequências / Trade-offs:**
  * *Positivo:* Alta coesão e facilidade de manutenção — cada domínio reúne tudo o que precisa em sua própria pasta, facilitando o aprendizado de C# e LINQ.
  * *Trade-off:* Deve-se manter a disciplina de não permitir que o `Service` de um domínio altere diretamente a `Entity` de outro domínio, restringindo o cruzamento entre módulos a consultas de leitura via `IRepository`.

### ADR-003: Preparação de Extensibilidade para IA, Google Drive e WhatsApp
* **Contexto:** As fases seguintes incluirão exportação de atas para Google Docs/Drive, chat analítico com Gemini API (e fallback via OpenRouter) e mensageria via WhatsApp.
* **Decisão:** Prever a tabela `Embedding` (`vector(768)` + `metadata JSONB`) e as colunas `presents`/`faults` (`JSONB`) na modelagem do banco desde o início, mas implementar os módulos `Meetings`, `AiChat` e `Messaging` apenas nas Fases 2 e 3.
* **Consequências / Trade-offs:**
  * *Positivo:* Garante que o banco de dados não precise passar por refatorações estruturais ao evoluir do MVP local para as funcionalidades de IA e automação.
  * *Trade-off:* Algumas colunas JSON e a tabela de embeddings permanecerão ociosas durante a Fase 1.