# Panel Ward — Roadmap de implementação e aprofundamento em Java

**Status:** planejamento (nenhuma etapa de código executada nesta entrega)  
**Base:** documentação revisada do Projeto Ala, especialmente `03-arquitetura-e-stack.md`, `07-plano-de-execucao.md` (T-01 a T-13) e README de decisões pendentes.

## Objetivo

Construir o sistema completo em fatias verticais, dominando Java intermediário/avançado, Spring e persistência enquanto se implementam funcionalidades reais. Não repetir aulas de sintaxe ou POO básica. Priorizar explicações causais, experimentos pequenos, testes e trade-offs.

## Contexto e decisões de partida

- Reutilizar o Docker Compose `panel-ward` fornecido: serviço `db`, imagem `pgvector/pgvector:pg16`, volume `postgres_data`, health check, variáveis `POSTGRES_*` e scripts `infra/postgres/init/`.
- Backend local: JDBC `jdbc:postgresql://127.0.0.1:${POSTGRES_PORT:-5433}/<banco>` (a expressão `${POSTGRES_PORT:-5433}` é sintaxe de shell/Compose; em configuração Spring o default é `${POSTGRES_PORT:5433}`). Dentro da rede Compose: `db:5432`.
- Java e NVM já instalados; verificar versão efetiva, JDK e Node antes de iniciar. Baseline documental: Java 21 LTS, Spring Boot 4.1.x, springdoc 3.x, Maven Wrapper. Confirmar versões disponíveis e compatíveis no setup, sem assumir que já estão instaladas.
- Manter monólito modular com `modules/<dominio>/{controller,service,repository,entity,schema}`, `shared/` restrito a infraestrutura transversal; Angular, PrimeNG e Apache ECharts. Spring MVC síncrono e JPA. Não adicionar microserviços, mensageria ou cache sem necessidade.
- Flyway versiona o schema; Hibernate usa `ddl-auto=validate`. Conferir scripts de init e schema existente antes da primeira migração. Scripts de init do PostgreSQL só rodam automaticamente na inicialização de um diretório de dados vazio. Não executar `docker compose down -v`, não usar `clean` do Flyway nem ativar baseline automático para contornar falhas. Se já houver tabelas, diagnosticar e definir estratégia de adoção não destrutiva.
- Arquivo `.env` do Compose não é carregado automaticamente pelo Spring Boot executado no host; configurar variáveis no ambiente/IDE ou mecanismo de importação explícito que seja verificado. Não commitar credenciais.
- Ambiente sem login: bind local e somente dados fictícios. Segurança e privacidade são transversais; autenticação completa será antecipada em relação às integrações externas com dados reais. Não enviar dados pessoais a provedores de IA ou mensageria sem autorização e controles adequados.
- Nome `panel-ward` adotado para a pasta/infraestrutura neste plano, sem renomear o pacote Java `br.com.projetoala` proposto anteriormente. Confirmar nomes definitivos no setup.

## Método de trabalho por etapa

1. Objetivo e dependências: explicar o problema e critérios de aceite.
2. Conceitos: distinguir Java SE, Spring, bibliotecas, banco e frontend; apresentar exemplos pequenos e comparações quando úteis.
3. Decisão de implementação: explicar a abordagem, alternativas e trade-offs.
4. Implementar em incrementos, informando caminho de cada arquivo, imports e comandos.
5. Executar testes e experiências de depuração, conferir resultado real e corrigir falhas.
6. Criar `docs/implementacao/NN-nome.md` usando o template fornecido. Registrar comandos usados, saída esperada e observada, arquivos, decisões, conceitos e pendências; não registrar segredos.
7. Propor exercícios/perguntas de revisão e commit. Só marcar concluído quando os critérios forem realmente verificados; distinguir comandos sugeridos de executados.

## Roadmap

### Fase A — Fundação (T-01)

#### 00 — Diagnóstico do ambiente e infraestrutura existente
- Implementação: revisar árvore de arquivos, `.env` sem expor valores sensíveis, versões e status de `db`; verificar extensão `vector`, schema e scripts de init. Confirmar porta efetiva e nome do banco.
- Java: JDK vs JVM vs JRE, bytecode, `JAVA_HOME`, classpath, compatibilidade de versão; explicar o que o Maven Wrapper utiliza.
- Comandos iniciais, a executar no ambiente do desenvolvedor:
  ```bash
  java -version
  javac -version
  printf '%s\n' "$JAVA_HOME"
  nvm --version
  node --version
  npm --version
  docker compose version
  docker compose up -d db
  docker compose ps
  docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT extname, extversion FROM pg_extension;"'
  docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "\dt"'
  ```
- Aceite: JDK compatível, banco saudável, porta e estado da extensão/schema conhecidos; nenhum volume removido. Se Node ainda não estiver ativo, resolver pelo NVM na etapa 04.
- Registro: `00-diagnostico-ambiente.md`.

#### 01 — Inicialização do Spring Boot e Maven
- Implementação: gerar projeto Maven com versões compatíveis, wrapper, pacote raiz, classe principal, perfis de configuração, endpoint simples de diagnóstico (ou Actuator quando configurado), primeiro teste de contexto. Dependências adicionadas conforme necessidade.
- Java: compilação para bytecode, classloading, JAR, anotações e retenção, reflexão em runtime; Maven lifecycle (`compile`, `test`, `package`, `verify`), BOM, transitividade e escopos.
- Spring: IoC, DI por construtor, `ApplicationContext`, component scanning, `@SpringBootApplication`, auto-configuração, beans e ciclo de vida.
- Aceite: aplicação executa em loopback, teste inicial passa, versões fixadas no POM; explicar como um bean é descoberto e injetado.
- Registro: `01-spring-boot-maven.md`.

#### 02 — JDBC, JPA, Flyway e PostgreSQL
- Implementação: datasource, HikariCP, perfis, Flyway, `ddl-auto=validate`, migração inicial segura (extensão e estruturas previstas conforme diagnóstico), Actuator health. Teste com PostgreSQL isolado via Testcontainers, sem tocar no volume local. Base de auditoria e soft delete é definida agora e exercitada em Metas.
- Java: interfaces de JDBC, `DataSource`, `try-with-resources`, `AutoCloseable`, exceções checked/unchecked, gestão de recursos.
- JPA: especificação vs implementação Hibernate, `EntityManager`, persistence context, ciclo de estados (transient/managed/detached/removed), dirty checking, flush vs commit, identidade. Flyway não gera schema a partir de entidades.
- Aceite: migrações repetíveis por execução sem reaplicação das versionadas, banco e health OK; teste confirma schema e conexão em banco isolado.
- Registro: `02-persistencia-e-migracoes.md`.

#### 03 — Infraestrutura HTTP, erros e arquitetura de testes
- Implementação: estrutura modular, CORS, validação, `ProblemDetail`, `@RestControllerAdvice`, configuração segura local, logs com correlation ID, OpenAPI/Swagger, setup JUnit/Mockito/MockMvc/Testcontainers. Testar comportamento de erro e acesso local. Não criar abstrações genéricas sem uso.
- Java: records e imutabilidade rasa, generics e type erasure, `ResponseEntity<T>`, hierarquia de exceções, metadados por anotações, reflexão vs proxies.
- Spring: DispatcherServlet, conversão Jackson, validação Bean Validation, filtros vs interceptadores vs advice; escopos de beans, segurança local fail-closed fora do perfil local.
- Aceite: JSON consistente, erros previsíveis e sem detalhes internos, CORS limitado, docs acessíveis localmente, testes HTTP e integração funcionais.
- Registro: `03-http-erros-testes.md`.

#### 04 — Shell Angular e integração inicial
- Implementação: selecionar Node compatível com Angular via NVM, criar frontend standalone, rotas lazy, PrimeNG, ECharts, menu, configuração da API, HttpClient e interceptor de erros, estados de loading/erro/vazio.
- Conceitos: contratos REST e separação de fronteiras; TypeScript, Signals, Observables/RxJS e injeção de dependência no Angular (diferenciar de Spring).
- Aceite: navegador acessa shell e API local; rotas e tratamento de falha funcionam.
- Registro: `04-angular-shell.md`.

### Fase B — MVP funcional (T-02 a T-09)

Para cada fatia: migração SQL → entidade/repositório → service e DTOs → controller/contrato HTTP → testes → tela Angular → registro Markdown. Não criar migrations futuras sem manter a ordem definida em T-01; novas migrations devem ser imutáveis após aplicadas.

#### 05 — Metas anuais (T-02)
- Implementação: CRUD `/api/targets`, `Target`, enum, DTOs records, índice único parcial por indicador/ano, auditoria, soft delete, validação de metas e mapeamento 409, tela de metas.
- Java: generics (`JpaRepository<Target, UUID>`), enums com comportamento quando útil, `Optional` como retorno, records, `BigDecimal` (`compareTo` vs `equals`), encapsulamento de invariantes.
- Spring/JPA: implementação de repository em runtime, proxies AOP, `@Transactional`, rollback, dirty checking, restrições do banco vs validação antecipada; concorrência no cadastro; `@SQLRestriction` e consultas nativas.
- Aceite: CRUD, valor inválido, conflito inclusive concorrente, recadastro após soft delete, testes unitários, HTTP e reais em PostgreSQL.
- Registro: `05-metas-anuais.md`.

#### 06 — Discursantes (T-03)
- Implementação: CRUD `/api/speakers`, histórico anterior e contagem no ano, filtros, tabela. Definir normalização de nome e edição de posição antes dos testes.
- Java: `LocalDate`, `Comparator`, `equals/hashCode` e identidade JPA, Unicode/normalização, projeções por interface/record, Streams vs processamento no banco.
- JPA: JPQL vs SQL nativo, parametrização, índices, N+1 e `EXPLAIN` quando necessário.
- Aceite: histórico entre anos, edições e exclusões recalculadas; limitação por homônimos documentada.
- Registro: `06-discursantes.md`.

#### 07 — Convites em PDF (T-04)
- Implementação: porta `InvitationPdfRenderer`, adaptador Playwright Java/Chromium, templates em resources, escape HTML, timeout, endpoint PDF e download Angular. Confirmar se edição de template/cópia de texto entra no MVP.
- Java: interfaces funcionais quando úteis, Strategy/Adapter, inversão de dependência, `InputStream`, `byte[]`, recursos do classpath/JAR, `try-with-resources`, limites de memória e execução concorrente; verificar thread-safety do navegador.
- Aceite: PDF válido, texto e acentos corretos, HTML escapado, falhas tratadas e teste do renderizador real.
- Registro: `07-convites-pdf.md`.

#### 08 — Frequência sacramental (T-05)
- Implementação: CRUD `/api/sacraments`, média diária/mensal/anual conforme contrato (frequência diária e médias mensal/anual), múltiplos anos, dados ausentes distintos de zero, JSONB preparado e gráficos comparativos.
- Java: Streams, lambdas, method references, `Collectors.groupingBy`, `Map`, `YearMonth`, operações intermediárias/terminais e avaliação lazy, arredondamento; SQL vs agregação em memória.
- JPA: projeções agregadas e consultas eficientes, mapeamento JSONB quando necessário.
- Aceite: médias corretas inclusive quando mês não possui registro, atualização dos gráficos após CRUD, testes de períodos.
- Registro: `08-frequencia-sacramental.md`.

#### 09 — Batismos (T-06)
- Implementação: CRUD `/api/baptisms`, organização, séries mensal/acumulada, meta dinâmica inteira e gráficos. Definir mês atual incluso ou não, histórico, meta inteira e escopo dos filtros antes de implementar.
- Java: `Clock`, `ZoneId`, `YearMonth`, divisão inteira e arredondamento, `EnumMap`, funções puras, testes parametrizados JUnit e injeção de tempo.
- Aceite: saldo de 5 em 2 meses gera 3; meta ausente, atingida, dezembro e ano histórico tratados segundo decisão registrada.
- Registro: `09-batismos.md`.

#### 10 — Indicadores de acompanhamento (T-07)
- Implementação: CRUD `/api/follow-ups`, três grupos de tela, cinco tipos de dados, índice parcial, médias, linhas de meta e gráficos. Definir referência de recomendações sem dupla contagem.
- Java: enums com mapeamento, switch expressions, Strategy/composição quando houver variação real, `Predicate` e `Function` quando justificadas, DRY vs abstração prematura.
- Aceite: filtros isolados, duplicidades bloqueadas, média correta e recomendações sem somar total com seus componentes.
- Registro: `10-acompanhamentos.md`.

#### 11 — Ofertas de jejum (T-08)
- Implementação: CRUD `/api/fastings`, valores monetários, validação entre campos, saldo, média, gráficos e doadores. Não inventar acumulado de doadores únicos: confirmar significado de `firstDonation` e cobertura anual; se insuficiente, registrar indisponibilidade e acordar contrato.
- Java: `BigDecimal`, scale, precisão, `RoundingMode`, value objects se úteis, invariantes, validação cruzada de DTOs, redução com Streams.
- Aceite: centavos preservados, quantidades coerentes, duplicidade bloqueada e métrica de doadores com semântica verificável.
- Registro: `11-ofertas-jejum.md`.

#### 12 — Dashboard (T-09)
- Implementação: `/api/dashboard/gauges`, seis indicadores por mês/ano, consultas de leitura entre módulos, gauges ECharts, metas ausentes e dados inexistentes, comparação e performance.
- Java: composição, interfaces de leitura, DTOs de agregação, `EnumMap`, funções e políticas de cálculo, precisão de percentuais. Avaliar extensibilidade antes de aplicar Strategy; não paralelizar consultas sem medir.
- Spring/JPA: transações read-only, isolamento e consistência de leituras, orçamento de queries, profiling e índices.
- Aceite: seis fórmulas testadas, zero real vs ausência, metas ausentes, comportamento de batismos e recomendações acordado; medir latência conforme RNF, sem prometer valor não medido.
- Registro: `12-dashboard.md`.

#### 13 — Estabilização e qualidade do MVP
- Implementação: revisar todos os endpoints e contratos, validação Flyway, cobertura de regras críticas, testes E2E, tratamento de erros, logging e medição de performance; ArchUnit opcional se fizer sentido; CI local/GitHub Actions com Maven verify e build frontend.
- Java: análise de stack traces, thread dumps, heap/GC e JIT em nível prático, JFR e profiling com dados sintéticos, arquitetura testável. Diferença entre concorrência Java e transação no banco.
- Aceite: critérios T-01 a T-09 verificados, regressão automatizada, pendências funcionais e de segurança registradas; MVP local com dados fictícios.
- Registro: `13-qualidade-mvp.md`.

### Fase C — Segurança, expansão e operação

A antecipação da segurança completa (parte de T-13) em relação a integrações externas é uma decisão proposta neste roadmap. Evita expor dados sensíveis durante as próximas fases. O MVP continua local sem autenticação, exclusivamente com dados fictícios.

#### 14 — Autenticação e autorização (parte de T-13)
- Implementação: Spring Security, usuários e migrações RBAC, login/cadastro controlado conforme decisão, JWT access token, refresh rotativo e revogação, cookie seguro, regras por organização/recurso, rate limiting e tela de login. Revisar política CSRF conforme transporte dos tokens e CORS.
- Java/Spring: FilterChain, proxies de method security, `SecurityContext`, `ThreadLocal` e risco de propagação, contratos de `PasswordEncoder`, criptografia por bibliotecas confiáveis, transação/concorrência na rotação de token.
- Aceite: matriz RBAC testada (401/403, acesso cruzado negado), sessão revogada, refresh reutilizado rejeitado, ambiente remoto nunca sem autenticação, sem segredos em logs.
- Registro: `14-autenticacao-rbac.md`.

#### 15 — Frequência nominal JSON (T-10)
- Implementação: endpoint attendance, validação e persistência JSONB, upload/formulário e visualização; política de acesso e retenção antes de dados reais.
- Java: Jackson, generic type information/`TypeReference`, records aninhados, imutabilidade defensiva, JSON tree vs DTO tipado, mutabilidade e dirty checking.
- Aceite: JSON válido persiste, payload malformado rejeitado, testes de autorização e privacidade.
- Registro: `15-frequencia-nominal.md`.

#### 16 — Atas e Google Drive (T-11)
- Implementação: módulo Meetings, persistência, editor, porta de exportação Google Docs/Drive, cliente HTTP e gestão de falhas. Persistência local independente do provedor externo.
- Java: HTTP clients, Adapter, interfaces, exceções de integração, timeout, retry com backoff e idempotência; `CompletableFuture` apenas em experimento/uso justificado; transações não abrangem efeitos remotos automaticamente.
- Aceite: ata salva mesmo se exportação falhar, reenvio controlado e autorização; testes com stub do provedor.
- Registro: `16-atas-google-drive.md`.

#### 17 — Chat analítico e pgvector (T-12)
- Implementação: indexação, embeddings, busca semântica e consultas estruturadas autorizadas, Gemini e fallback OpenRouter, interface Angular. Confirmar dimensão 768 e modelo antes de indexar; isolamento por autorização, minimização e prevenção de vazamentos.
- Java: adapters de provedores, Strategy, processamento em lotes, backpressure como conceito, executores e `CompletableFuture`, virtual threads do Java 21 em laboratório se úteis, limites de conexões e concorrência. Não introduzir paralelismo sem necessidade/medição.
- Aceite: recuperação de fontes correta, timeout e fallback controlados, dados restritos não recuperados ou transmitidos indevidamente, testes com mocks/stubs.
- Registro: `17-chat-ia-pgvector.md`.

#### 18 — WhatsApp e mensageria externa (restante de T-13)
- Implementação: envio de avisos e convites, webhook autenticado quando aplicável, controle de consentimento, deduplicação, retries e status. Definir provedor antes de código real.
- Java: idempotência, state machine, concorrência, locks no banco, diferença entre executor e fila durável; Outbox como alternativa caso haja necessidade de entrega confiável.
- Aceite: evento repetido não duplica efeito, falhas tratadas, assinatura verificada, nenhum envio real involuntário em testes.
- Registro: `18-whatsapp.md`.

#### 19 — Deploy e observabilidade
- Implementação: Dockerfiles, perfis staging/prod, proxy HTTPS, segredos, CI/CD GitHub Actions, backup/restauração PostgreSQL, health/readiness, logs estruturados e Micrometer, alertas e rollback.
- Java: JVM em containers, memória heap vs native, shutdown hooks/graceful shutdown, GC, pool de threads e conexões, métricas, profiling e diagnóstico de incidentes.
- Aceite: staging validado com dados fictícios, restauração de backup testada, deploy protegido e reversível; produção condicionada à aprovação e requisitos de privacidade.
- Registro: `19-deploy-observabilidade.md`.

## Pendências funcionais a resolver na fatia correspondente

| Etapa | Decisão necessária |
|---|---|
| 02 | Estado atual do schema e scripts init; ordem final das migrações |
| 05/09 | Metas inteiras para batismos e política para metas decimais |
| 06 | Identidade nominal, homônimos, normalização e edição de posição |
| 07 | PDF fixo vs template editável/cópia de texto |
| 08/10/12 | Denominador das médias, arredondamento e ausência vs zero |
| 09/12 | Meses restantes, ano histórico e meta mensal dos gauges |
| 10/12 | Total de recomendações vs categorias; tratamento de ausência |
| 11 | Semântica de primeira doação e cálculo verificável de doadores únicos |
| 14 | Cadastro, papéis, escopo por organização e revogação |
| 15–18 | Retenção, autorização, consentimento e serviços externos |

## Organização da documentação

```text
docs/
├── especificacoes/             # sete documentos revisados e openapi.yaml
└── implementacao/
    ├── README.md                # índice e status por etapa
    ├── 00-roadmap-implementacao-e-estudos.md
    ├── TEMPLATE-etapa.md
    ├── 00-diagnostico-ambiente.md
    ├── 01-spring-boot-maven.md
    ├── ...                     # documentos criados à medida que a execução ocorrer
    └── 19-deploy-observabilidade.md
```

`00` no roadmap é o nome de um arquivo de planejamento, distinto do registro de diagnóstico. Manter documentos reais de implementação somente quando iniciarmos cada etapa, evitando histórico fictício.

## Definition of Done

- Requisitos e decisões registrados; contratos HTTP e SQL coerentes.
- Código explicado, arquitetura modular preservada, sem segredos nem dados pessoais em logs.
- Testes pertinentes executados e resultados registrados; se não houver acesso ao ambiente, o teste fica pendente.
- Frontend validado nas fatias funcionais, quando aplicável.
- Documentação da etapa com comandos, arquivos, conceitos, exercícios, dificuldades e critérios de aceite.
- Commit sugerido ou realizado pelo desenvolvedor; não afirmar que um commit foi feito sem evidência.

## Próximo passo

Executar a etapa 00 de diagnóstico, sem alterar banco ou gerar backend antes de conhecer o estado do ambiente. Depois iniciar Spring Boot/Maven com versões verificadas. Este documento não altera os sete documentos originais nem representa implementação concluída.
