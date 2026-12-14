# Projeto Ala — documentação técnica revisada

**Revisão 2 • 12/12/2026 • Backend Java + Spring Boot**

Este pacote substitui a baseline tecnológica anterior das sete etapas. Os documentos originais permanecem intactos. O escopo funcional, entidades, endpoints de negócio, Angular e roadmap foram preservados; os ajustes técnicos e as divergências herdadas estão explicitados abaixo.

## Índice

| Etapa | Documento | Conteúdo |
| --- | --- | --- |
| 1 | [PRD](01-prd.md) | Requisitos funcionais e não funcionais, fases e escopo |
| 2 | [UX e wireframes](02-ux-e-wireframes.md) | Fluxos, estados de interface e apuração dos gauges |
| 3 | [Arquitetura e stack](03-arquitetura-e-stack.md) | Monólito modular, estrutura Java, tecnologias e ADRs |
| 4 | [Modelagem de banco](04-modelagem-do-banco.md) | DER, nove entidades, tipos JPA, índices e migrações |
| 5 | [Contratos de API](05-contratos-de-api.md) | Rotas, payloads, OpenAPI, validação e erros |
| 6 | [Segurança e observabilidade](06-seguranca-ambientes-observabilidade.md) | RBAC, perfis, segredos, CI/CD, logs e saúde |
| 7 | [Plano de execução](07-plano-de-execucao.md) | Backlog T-01 a T-13, critérios de aceite e testes |
| Anexo | [openapi.yaml](openapi.yaml) | OpenAPI 3.0.3 importável em ferramentas de API |

## Baseline adotada

- Java 21 LTS, Spring Boot 4.1.x, Spring MVC (síncrono), Maven Wrapper; patch exato a fixar em T-01 após verificação de dependências.
- Spring Data JPA, Hibernate, PostgreSQL JDBC, Flyway (SQL versionado), HikariCP.
- Jackson, Jakarta Bean Validation, Spring MVC ProblemDetail, springdoc 3.x / Swagger UI.
- PostgreSQL 16 + pgvector, Docker Compose; Angular + PrimeNG + Apache ECharts.
- JUnit Jupiter, Mockito, MockMvc, Testcontainers; Spring Security, JWT e RBAC antes do deploy; Actuator, Micrometer, SLF4J e Logback.
- Playwright for Java/Chromium para convite em PDF. Rate limiting via Bucket4j. São escolhas técnicas propostas nesta revisão, não dependências já instaladas.
- API local `http://localhost:8080`, frontend `http://localhost:4200`, banco `localhost:5432`. A alteração da porta precisa ser refletida na configuração Angular.
- Pacote raiz proposto `br.com.projetoala`, artifact Maven `projeto-ala-api`; nomes podem ser alterados no setup.

## Decisões e pendências herdadas dos documentos originais

A revisão de stack não resolve silenciosamente divergências funcionais. Antes da fatia correspondente, registrar a decisão de negócio e atualizar as etapas afetadas.

| Tema | Divergência / risco | Encaminhamento proposto, sujeito à confirmação |
| --- | --- | --- |
| Convites (T-03/T-04) | PRD e UX descrevem edição de template e cópia de texto; etapas 4, 5 e 7 especificam HTML/CSS fixo e PDF, sem CRUD de template. O diagrama de arquitetura anterior também citava InvitationTemplate sem tabela correspondente. | Usar PDF estático como baseline técnica do backlog; decidir se edição e cópia também entrarão no MVP. Não criar tabela adicional sem aprovação. |
| Dashboard (T-09) | PRD cita filtro de ano; UX/API/backlog incluem mês e ano. | Seguir filtro de mês/ano conforme especificações detalhadas; confirmar se haverá painel anual separado. |
| Recomendações (T-07/T-09) | UX permite soma ou valor Total, o que pode contar categorias duas vezes. O enum real é RECOMMENDATION_TOTAL/LIMITED/ENDOWMENT. | Usar Total como referência, se registrado; definir o tratamento de ausência e as relações entre categorias. |
| Batismos (T-06/T-09) | Meta anual aceita decimal no contrato genérico, enquanto batismos requerem inteiro. O conceito de meses restantes e a meta histórica dos gauges não estão totalmente definidos. | Validar meta de batismos inteira; definir se o mês corrente é incluído, comportamento fora do ano corrente e série mensal histórica, usando Clock e fuso de São Paulo nos testes. |
| Doadores únicos (T-08) | As tabelas agregam quantidades mensais e não possuem identificação individual. Não se pode deduplicar pessoas a partir de totais mensais. | Somar firstDonation somente se significar primeira doação no ano, com cobertura de todos os meses; senão a métrica não é calculável com precisão sem dados adicionais. Não publicar uma soma de donorsCount como doadores únicos. |
| Discursantes (T-03) | Histórico usa nome, sem ID estável de pessoa. Homônimos e mudanças de grafia podem produzir erro; edição de posição difere entre UX e contrato. | Definir política de normalização e confirmar edição de posição. Manter o modelo nominal no MVP até decisão. |
| Médias e valores ausentes | Falta explicitar denominadores, regras de arredondamento, tratamento de mês sem dado e percentual com meta zero/ausente em todos os módulos. | Distinguir dado ausente de zero real; decidir arredondamento e denominadores antes dos testes de cada indicador. |
| RBAC e autenticação (T-13) | O schema original de users não contém roles, organização ou refresh tokens. | Planejar migrações próprias e autorização por recurso; não liberar dados reais em ambiente sem controle de acesso. |
| OpenAPI | Especificação original não cobria todos os erros citados no texto nem detalhava corpos de sucesso de algumas operações. | Nesta revisão foram adicionados schemas e respostas de erro 400/404/409/500 conforme operações. Corpos de sucesso anteriormente indefinidos permanecem para decisão/implementação; validar a compatibilidade com springdoc na CI. |

## Ordem de implementação

T-01 infraestrutura e setup → T-02 metas → T-03 discursantes → T-04 PDF → T-05 frequência sacramental → T-06 batismos → T-07 acompanhamentos → T-08 jejum → T-09 dashboard. Depois, T-10 a T-13 conforme roadmap. O setup inicial deve usar dados fictícios e executar somente em loopback.

## Validação desta entrega

Revisão documental, sem implementação de código executável ou testes de aplicação. O OpenAPI foi extraído da Etapa 5, revisado e analisado como YAML, com verificação de referências internas e preservação dos 26 métodos/rotas existentes. A compatibilidade exata dos artefatos Maven, renderização dos diagramas Mermaid e testes em PostgreSQL serão validados em T-01 e nas fatias posteriores. Os documentos foram entregues em Markdown, preservando formato e organização das fontes para versionamento Git.

Referências técnicas: [Spring Boot](https://docs.spring.io/spring-boot/), [Spring Data JPA](https://docs.spring.io/spring-data/jpa/reference/), [Spring Security](https://docs.spring.io/spring-security/reference/), [springdoc](https://springdoc.org/), [Flyway com Spring Boot](https://docs.spring.io/spring-boot/how-to/data-initialization.html), [Playwright Java](https://playwright.dev/java/).
