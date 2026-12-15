# Etapa 03 — Infraestrutura HTTP, tratamento de exceções e testes

Projeto: **Panel Ward** | Java 21 | Spring Boot 4.1.3 | Maven Wrapper 3.10.3

Estado: implementação orientada, aguardando execução e validação local. A etapa 02 foi declarada validada pelo desenvolvedor em 14/12/2026; seus logs detalhados não foram fornecidos. Os comandos a seguir são propostos, não um registro de execução efetiva desta etapa.

## 1. Objetivos e escopo

Preparar componentes transversais para os módulos de negócio: padronização de erros HTTP, validação declarativa, CORS, documentação OpenAPI, logs correlacionados e testes de camada web. Corrigir a anexação dinâmica do agente Mockito observada na etapa 01. Não criar tabelas ou alterar as migrações existentes; não introduzir autenticação nem disponibilizar a API na rede.

Este documento não reproduz implementações Java, TypeScript ou componentes Angular. Elas permanecem no código-fonte. São incluídas configurações XML/YAML, comandos, estrutura, conceitos, decisões e critérios de aceite.

## 2. Pré-requisitos

- Etapas 00–02 concluídas; PostgreSQL 16 + pgvector ativo, Flyway V1 e schema panel_ward.
- Spring Boot 4.1.3, Java 21 e Maven Wrapper.
- Docker acessível para os testes completos com Testcontainers.
- API restrita ao loopback, porta 8080. Frontend futuro em http://localhost:4200.
- Preservar as configurações de persistência, os testes anteriores e o Docker Compose.

## 3. Dependências e plugins Maven

Dentro de `backend`, verificar dependências atuais:

```bash
./mvnw dependency:tree -Dincludes=org.springframework.boot:spring-boot-starter-webmvc-test,org.mockito:mockito-core
```

Em `pom.xml`, inserir dentro do bloco `dependencies` (sem duplicar o starter de testes se já existir):

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>3.2.1</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc-test</artifactId>
    <scope>test</scope>
</dependency>
```

A versão 3.2.1 do springdoc é publicada no Maven Central e documentada como compatível com Spring Boot 4.1; foi escolhida explicitamente, não como atualização automática do Boot. O starter Web MVC de teste é modular no Spring Boot 4. Preservar o starter de validação já presente e as dependências de Testcontainers.

No bloco `properties` existente, adicionar uma propriedade vazia caso ainda não haja `argLine`:

```xml
<argLine></argLine>
```

Em `build/plugins`, preservar o plugin Spring Boot e mesclar estas configurações (não duplicar plugins existentes):

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-dependency-plugin</artifactId>
    <executions>
        <execution>
            <id>resolve-agent-path</id>
            <phase>initialize</phase>
            <goals>
                <goal>properties</goal>
            </goals>
        </execution>
    </executions>
</plugin>
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <configuration>
        <argLine>@{argLine} -javaagent:${org.mockito:mockito-core:jar}</argLine>
    </configuration>
</plugin>
```

`properties` expõe os caminhos dos artefatos resolvidos; Surefire fornece o agente à JVM de testes desde o início. A expansão tardia de `argLine` preserva argumentos adicionados por ferramentas como JaCoCo. Caso já exista uma configuração de argumentos JVM, mesclar, em vez de descartá-la. A configuração pressupõe Mockito Core no classpath de testes, resolvido pelo starter; verifique a árvore de dependências. O aviso de CDS pode continuar aparecendo mesmo após a eliminação da anexação dinâmica. A execução direta de testes pela IDE pode exigir sua própria configuração de agente.

## 4. Arquitetura e arquivos

```text
backend/src/
├── main/
│   ├── java/br/com/panelward/shared/
│   │   ├── config/
│   │   │   ├── JpaConfig.java                  # Existente
│   │   │   └── CorsConfig.java
│   │   ├── exception/
│   │   │   ├── ResourceNotFoundException.java
│   │   │   ├── ConflictException.java
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── observability/
│   │   │   └── RequestLoggingFilter.java
│   │   ├── health/                             # Existente
│   │   └── persistence/                        # Existente
│   └── resources/
│       ├── application.yml
│       └── application-local.yml
└── test/java/br/com/panelward/
    ├── HttpInfrastructureTest.java
    └── ...                                     # Testes existentes
```

Criar diretórios dentro de `backend`:

```bash
mkdir -p src/main/java/br/com/panelward/shared/{config,exception,observability}
```

As exceções de aplicação expressam situações de negócio sem depender de HTTP. O advice converte essas situações e erros MVC em respostas adequadas. O filtro atribui um UUID de correlação gerado pelo servidor, registra duração e status observado, e limpa o contexto no encerramento. O CORS é permitido apenas nos profiles local/test. A classe de teste contém um controller auxiliar exclusivo do ambiente de testes; nenhuma rota artificial de validação será adicionada ao código de produção.

## 5. Configurações YAML

Mesclar os blocos abaixo no `application.yml`, sem eliminar as propriedades da etapa 02:

```yaml
springdoc:
  api-docs:
    enabled: false
    version: openapi_3_0
  swagger-ui:
    enabled: false
  paths-to-match: /api/**

logging:
  pattern:
    level: "%5p [requestId=%X{requestId:-}]"
```

Mesclar no `application-local.yml`, mantendo o DataSource:

```yaml
springdoc:
  api-docs:
    enabled: true
  swagger-ui:
    enabled: true
```

A documentação fica desativada por padrão e é habilitada explicitamente no profile local. A escolha de OpenAPI 3.0 mantém a família de versões da especificação original (3.0.3), sem prometer que o gerador emitirá exatamente o mesmo patch ou todos os detalhes de contrato. Os contratos de negócio deverão ser refinados e comparados nas próximas etapas. O Actuator e o endereço loopback permanecem como estavam.

## 6. Padrão de erros HTTP

RFC 9457 atualiza a especificação de Problem Details. Os campos padronizados são type, title, status, detail e instance. Adicionaremos requestId e, em erros de validação, errors (mapa de nomes de campo ou parâmetro para listas de mensagens). O content-type esperado é application/problem+json. Exceções de negócio recebem os status 404 ou 409. Erros de entrada recebem 400; recursos inexistentes, 404; métodos inválidos, 405; tipo de mídia não aceito/suportado, 406/415; falhas internas, 500 com descrição genérica. A implementação herda o tratamento MVC de status e cabeçalhos importantes em vez de convertê-los indiscriminadamente em 500.

| Situação | Tratamento |
|---|---|
| DTO inválido | MethodArgumentNotValidException; agrupar FieldError e erros globais |
| Parâmetro de método inválido | HandlerMethodValidationException; distinguir entrada 400 de retorno inválido 500 |
| JSON ilegível | HttpMessageNotReadableException; mensagem genérica |
| Registro inexistente | ResourceNotFoundException; mensagem pública segura |
| Conflito de negócio | ConflictException; mensagem pública segura |
| Exceção inesperada | 500 sem stack trace ou mensagem interna na resposta |

O advice trata exceções resolvidas pelo MVC, não qualquer erro que ocorra antes do DispatcherServlet. Erros de filtros, rejeição CORS, futuras falhas de autenticação e respostas já comprometidas têm caminhos próprios. Mensagens de validação devem ser definidas de forma que não incluam valores sensíveis. Consultas SQL nativas e conflitos de banco serão tratados por regra específica no módulo correspondente, não como um 409 universal.

## 7. Conceitos avançados de Java e Spring

### Checked e unchecked exceptions

Checked exceptions precisam ser capturadas ou declaradas quando escapam do método, conforme as regras do compilador. RuntimeException e suas subclasses não exigem essa declaração. Isso não define se um erro é recuperável. Exceções de negócio são unchecked neste projeto porque representam falhas do caso de uso e podem atravessar as camadas até um tratador central. Não capturar Throwable indiscriminadamente. O rollback padrão do Spring reage a RuntimeException e Error; checked exceptions exigem regra explícita quando necessário.

### Generics, wildcards e type erasure

ResponseEntity parametriza o tipo de corpo, permitindo distinguir respostas de sucesso e erro com segurança estática. Map de String para List de String agrupa múltiplas falhas por campo. Generics são invariantes: uma coleção de subtipo não é automaticamente uma coleção do supertipo. Wildcards com limite superior servem sobretudo para ler valores de uma família de tipos; limites inferiores ajudam a consumir valores. A JVM não mantém todos os parâmetros genéricos das instâncias como tipos concretos em execução: o compilador aplica erasure, conversões e, em alguns casos, métodos bridge. Assinaturas genéricas podem permanecer nos metadados da classe e ser examinadas por reflexão. Jackson e Spring exploram essas assinaturas para resolver tipos de transporte.

### Bean Validation

Jakarta Validation é a especificação; Hibernate Validator é a implementação habitual. Anotações representam constraints declarativas. A validação de DTOs acontece antes do controller quando acionada por Valid; constraints diretas em parâmetros podem acionar a validação de métodos do MVC. NotBlank rejeita texto nulo, vazio ou só com espaços; Size limita tamanho sem rejeitar null; NotNull é necessário para distinguir valor ausente; Min/Max validam limites. DTOs usam Integer quando ausência é inválida, pois o primitivo int não representa null. Validação estrutural pertence à borda; invariantes de negócio e consistência referencial pertencem ao domínio/service e banco. Validações customizadas com ConstraintValidator ficarão para necessidades concretas (ex.: metas ou jejum).

### Servlet Filters e Interceptors

Filtros Servlet envolvem o DispatcherServlet e podem executar antes e depois do processamento MVC. HandlerInterceptor é específico do MVC e dispõe de informações sobre o handler selecionado. OncePerRequestFilter oferece controle sobre reexecução durante dispatches; não significa uma única execução universal em todos os tipos de dispatch. O filtro desta etapa atende requisições síncronas; propagação de contexto e medição de operações assíncronas exigirão refinamento.

### MDC, ThreadLocal e medição de duração

MDC associa chaves de diagnóstico ao contexto de execução, tipicamente local à thread no Logback. Threads do servidor são reutilizadas; deixar o identificador no MDC pode contaminar logs da próxima requisição. A limpeza em finally, ou por recurso AutoCloseable, é necessária. Não presumir propagação automática para executores ou outras threads. O identificador gerado pelo servidor é retornado em X-Request-Id; não confiamos em identificadores arbitrários fornecidos por clientes. System.nanoTime mede intervalos de forma monotônica e não representa horário de calendário. Não registrar corpo, query string, credenciais, nomes ou valores pessoais; preferir o padrão de rota em vez do caminho bruto. Em falha que escapa do filtro, status observado antes do error dispatch pode não ser o status final.

### AOP, proxies e instrumentação

AOP separa comportamentos transversais da lógica de negócio. O Spring utiliza proxies de interfaces (JDK) ou de classes (subclasses geradas); limitações incluem chamadas internas que não passam pelo proxy e restrições a métodos finais/privados conforme o mecanismo. ControllerAdvice usa o mecanismo de resolução de exceções MVC, não é automaticamente um aspecto AOP. Mockito inline utiliza instrumentação JVM, com Byte Buddy para transformação de classes; isso é diferente de interceptar chamadas por um proxy Spring. O Java 21 emite avisos para carregamento dinâmico de agentes (JEP 451). Configurar o agente na inicialização dos testes evita depender desse mecanismo futuro. Não habilitar agentes desnecessários no ambiente de produção.

### CORS e OpenAPI

Origem é a combinação de esquema, host e porta. O navegador aplica a política de mesma origem e pode enviar uma requisição preflight OPTIONS. Liberar apenas http://localhost:4200 para /api/** em local/test; sem cookies cross-origin nesta etapa. X-Request-Id deve estar exposto para leitura pelo frontend. CORS não é autenticação, não restringe clientes como curl e não torna uma API pública segura. OpenAPI descreve o contrato; Swagger UI é um cliente interativo. A geração por introspecção não substitui a especificação de todas as regras de negócio, exemplos e respostas de erro.

## 8. Estratégia de testes

- Teste unitário: classe isolada, sem contexto Spring; Mockito é opcional para substituir colaboradores.
- Web slice: WebMvcTest carrega a infraestrutura MVC, advice, filtros e controller selecionado; MockitoBean substitui o service por mock. MockMvc utiliza o pipeline MVC sem iniciar servidor real. Não precisa do PostgreSQL ou Testcontainers para esta classe.
- Integração completa: os testes anteriores continuam exercitando servidor HTTP, contexto, JPA e banco descartável. O Docker continua necessário para o build completo.

Casos da nova classe HttpInfrastructureTest: resposta 200 com JSON e header de correlação; exceção de registro ausente 404; conflito 409; falha inesperada 500 sem mensagem interna; DTO inválido 400 com errors; JSON malformado 400; parâmetro inválido 400; CORS preflight permitido e origem indevida rejeitada. Teste auxiliar não é endpoint publicado. Verificar também o status 405 por método não suportado, quando aplicável. Todos os resultados são esperados, ainda não observados.

## 9. Comandos de execução e validação

```bash
cd ~/Documents/panel-ward/backend
./mvnw dependency:tree -Dincludes=org.springdoc:*,org.mockito:mockito-core,org.springframework.boot:spring-boot-starter-webmvc-test
./mvnw -Dtest=HttpInfrastructureTest test
./mvnw clean verify
```

Executar a aplicação local usando as credenciais já configuradas (apenas se o .env for confiável e compatível com Bash):

```bash
set -a
source ../.env
set +a
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

Em outro terminal:

```bash
curl -i http://127.0.0.1:8080/api/status
curl -i http://127.0.0.1:8080/api/rota-inexistente
curl -i -X POST http://127.0.0.1:8080/api/status
curl -i -X OPTIONS http://127.0.0.1:8080/api/status \
  -H 'Origin: http://localhost:4200' \
  -H 'Access-Control-Request-Method: GET'
curl -i -X OPTIONS http://127.0.0.1:8080/api/status \
  -H 'Origin: https://example.com' \
  -H 'Access-Control-Request-Method: GET'
curl -i http://127.0.0.1:8080/actuator/health
curl -fsS http://127.0.0.1:8080/v3/api-docs -o /tmp/panel-ward-openapi.json
```

Swagger UI: http://127.0.0.1:8080/swagger-ui/index.html. Conferir status HTTP, X-Request-Id, Content-Type e correspondência do identificador entre resposta e logs. O preflight permitido deve apresentar Access-Control-Allow-Origin para a origem Angular; o rejeitado não deve conceder essa permissão (normalmente 403). O endpoint de validação auxiliar existe apenas no teste, portanto não deve ser chamado via curl. Health deve continuar UP. Swagger deve listar a API implementada, não os módulos futuros.

## 10. Problemas previstos

| Sintoma | Diagnóstico |
|---|---|
| MockMvc ou WebMvcTest não encontrado | Conferir starter Web MVC de teste e pacote do Boot 4 |
| Falha ao iniciar JVM de testes | Verificar argLine, dependência Mockito e execução do goal properties |
| Aviso de CDS remanescente | Não confundir com anexação dinâmica; não é falha de teste |
| Teste web tentando acessar banco | Conferir uso do slice e imports de configurações JPA |
| Swagger 404 | Conferir profile local e flags de habilitação |
| CORS 403 | Conferir Origin exata e profile; porta e esquema fazem parte da origem |
| Erro 500 contendo detalhes internos | Rever advice, messages e caminhos de erro fora do MVC |

## 11. Exercícios de revisão

1. Explique a diferença entre filter, interceptor, controller advice e um aspecto AOP.
2. Por que uma validação de DTO pode falhar antes do service? Quando a regra deve estar no banco?
3. Qual diferença entre ResponseEntity parametrizado e uma resposta sem tipo genérico? O que é type erasure?
4. Por que o MDC deve ser limpo mesmo quando ocorre exceção? O que muda se outra thread processar a requisição?
5. Por que um teste MockMvc não substitui um teste com servidor HTTP real e Testcontainers?
6. Por que configurar o Mockito como agente no início da JVM é diferente de esconder o aviso de self-attach?
7. Por que CORS não garante autorização e um curl pode acessar uma API com CORS restrito?
8. Por que nem toda exceção de integridade relacional deveria virar 409?

## 12. Critérios de aceite e versionamento

- [ ] Dependências e plugins adicionados sem duplicidades.
- [ ] Erros MVC preservam status e cabeçalhos relevantes, com corpo ProblemDetail.
- [ ] Respostas de validação contêm errors sem valores rejeitados sensíveis.
- [ ] X-Request-Id corresponde ao identificador no corpo de erro e no log.
- [ ] CORS permite exclusivamente a origem local configurada; sem credenciais.
- [ ] Swagger/OpenAPI disponíveis no profile local, desativados por padrão.
- [ ] Testes web passam sem banco; build completo passa com Testcontainers.
- [ ] Aviso de anexação dinâmica do Mockito não aparece na execução Maven; eventual aviso CDS registrado separadamente.
- [ ] API e health check continuam funcionando.
- [ ] Documento registrado sem reproduzir código-fonte Java/TypeScript.

Após validação, conferir alterações antes de versionar (a partir da raiz):

```bash
git status --short
git diff --check
git add backend/pom.xml backend/src docs/implementacao/03-http-erros-testes.md
git diff --cached --stat
git commit -m "feat: add shared HTTP infrastructure and web tests"
```

Não incluir .env ou dados pessoais no commit. Não executar commit antes dos testes. Próxima etapa: inicialização do Angular, PrimeNG, ECharts, shell de navegação e integração HTTP.

## 13. Referências técnicas

- Spring MVC — Error Responses: https://docs.spring.io/spring-framework/reference/7.0/web/webmvc/mvc-ann-rest-exceptions.html
- Spring MVC — Validation: https://docs.spring.io/spring-framework/reference/7.0/web/webmvc/mvc-controller/ann-validation.html
- Spring Boot — Testing: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
- Spring Boot — Logging: https://docs.spring.io/spring-boot/reference/features/logging.html
- Springdoc — compatibilidade e configuração: https://springdoc.org/
- Maven Central — springdoc 3.2.1: https://central.sonatype.com/artifact/org.springdoc/springdoc-openapi-starter-webmvc-ui/3.2.1
- Mockito — agente de testes: https://javadoc.io/doc/org.mockito/mockito-core/latest/org.mockito/org/mockito/Mockito.html
- JEP 451: https://openjdk.org/jeps/451
- RFC 9457: https://www.rfc-editor.org/rfc/rfc9457
