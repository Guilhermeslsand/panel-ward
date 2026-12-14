# Etapa 02 — Persistência, PostgreSQL, JPA, Hibernate e Flyway

- **Status:** implementação proposta, aguardando execução local.
- **Data:** 2026-12-14.
- **Backlog:** T-01 (infraestrutura); depende das etapas 00 e 01.
- **Commit:** não verificado.

## 1. Objetivos

Conectar a API ao PostgreSQL 16 + pgvector existente, separar configurações de ambiente, versionar o schema com Flyway, preparar auditoria e exclusão lógica e verificar o acesso a dados em PostgreSQL descartável via Testcontainers. Nenhum CRUD de negócio nesta etapa. A primeira entidade concreta será Target na etapa 05.

## 2. Estado anterior

Build da etapa 01 confirmado pelo log de 14/12/2026: Java 21.0.13.1 Temurin, Maven Wrapper 3.10.3, Spring Boot 4.1.3, Tomcat 11.0.27, 2 testes aprovados, JAR repacotado, 5,584 s. O usuário confirmou pgvector ativo, Node 24.24.0 e npm 11.21.3. Docker Compose existente usa porta host 5433 por padrão, container 5432, volume persistente e scripts de init. Não apagar volume, não recriar compose. O conteúdo dos scripts e tabelas existentes não foi inspecionado pelo assistente.

## 3. Decisões técnicas

| Decisão | Justificativa |
|---|---|
| Spring Data JPA + Hibernate | Repositórios e ORM, mantendo SQL nativo disponível para necessidades específicas. |
| JDBC + HikariCP | Acesso bloqueante e pool de conexões, compatíveis com Spring MVC. |
| Flyway + `ddl-auto: validate` | Uma única fonte de verdade para DDL; Hibernate verifica mapeamentos, não cria tabelas. |
| Schema `panel_ward` | Proposta nova para isolar tabelas da aplicação e histórico Flyway dos objetos da extensão já existente em `public`. Se houver tabelas de negócio prévias, interromper e revisar migração antes de avançar. |
| V1 apenas habilita vector | Reproduz pré-requisito em ambiente novo; não altera dados existentes. |
| Profiles local/test | Desenvolvimento usa credenciais externas; testes usam container descartável e conexão fornecida pelo Spring. |
| Auditoria Spring Data e soft delete explícito | Reutilização de campos temporais; não confundir filtro de leitura com operação de exclusão. |
| Testcontainers 2.x | Mesmo PostgreSQL e pgvector do desenvolvimento, sem usar o volume local. |

## 4. Implementação passo a passo

### 4.1. Inspecionar o banco e scripts existentes

Na raiz do repositório:

```bash
docker compose up -d db
docker compose ps
docker compose port db 5432
find infra/postgres/init -maxdepth 2 -type f -print
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT e.extname, n.nspname FROM pg_extension e JOIN pg_namespace n ON n.oid=e.extnamespace;"'
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "\dt *.*"' 
```

O último comando inclui tabelas de sistema; procure tabelas de negócio em `public` ou `panel_ward`. Inspecione os scripts sem divulgar credenciais. Scripts do entrypoint são executados quando o diretório de dados está vazio; Flyway executa migrações pendentes ao iniciar a aplicação. Caso os scripts criem tabelas de negócio, pare e reconcilie antes de executar migrações. Não use `docker compose down -v`.

### 4.2. Dependências Maven

Adicionar ao bloco `<dependencies>` do `backend/pom.xml`, preservando as existentes. Não duplicar entradas nem trocar o parent 4.1.3. O BOM gerencia versões. Boot 4 exige o starter Flyway e o módulo PostgreSQL; Testcontainers 2 usa artefatos e pacotes atualizados.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-flyway</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-testcontainers</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers-postgresql</artifactId>
    <scope>test</scope>
</dependency>
```

O starter JPA traz Hibernate, Spring Data JPA, JDBC e HikariCP transitivamente. O driver PostgreSQL em runtime está disponível também nos testes; nosso código usa interfaces JDBC/JPA, não classes específicas do driver. As dependências test não entram no JAR de produção.

### 4.3. Configuração comum

`backend/src/main/resources/application.yml` (preservar outros ajustes existentes):

```yaml
spring:
  application:
    name: panel-ward-api
  datasource:
    hikari:
      maximum-pool-size: 5
      minimum-idle: 1
      connection-timeout: 5000
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        default_schema: panel_ward
        jdbc:
          time_zone: UTC
  flyway:
    enabled: true
    locations: classpath:db/migration
    default-schema: panel_ward
    schemas: panel_ward
    create-schemas: true
    baseline-on-migrate: false
    clean-disabled: true

server:
  address: 127.0.0.1
  port: 8080

management:
  endpoints:
    web:
      exposure:
        include: health
  endpoint:
    health:
      show-details: never
```

`backend/src/main/resources/application-local.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${POSTGRES_HOST:127.0.0.1}:${POSTGRES_PORT:5433}/${POSTGRES_DB}
    username: ${POSTGRES_USER}
    password: ${POSTGRES_PASSWORD}
```

Não há profile default apontando para o banco local. Ativamos `local` explicitamente; produção ganhará configuração própria. Não adicionar `spring.flyway.url`, pois Flyway deve usar a conexão da aplicação. JPQL/Hibernate usa `default_schema`; consultas SQL nativas devem qualificar `panel_ward.tabela` ou configurar search_path deliberadamente. Não assumir que o schema da extensão é public sem conferir. `ddl-auto: validate` não substitui testes de constraints, índices, tipos especiais e todas as regras de negócio.

### 4.4. Primeira migração

```bash
cd backend
mkdir -p src/main/resources/db/migration
```

`src/main/resources/db/migration/V1__enable_pgvector.sql`:

```sql
CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;
```

Flyway cria o schema `panel_ward` e registra a versão na tabela `panel_ward.flyway_schema_history`. Se vector já existir, a instrução não reinstala nem move a extensão. Se estiver em outro schema, registrar e ajustar futuras referências vetoriais. Se não existir, a role de migração precisa de permissões; não conceder superusuário à aplicação em produção. Se `panel_ward` já estiver populado sem histórico, parar e analisar; não ligar baseline automático nem usar clean. Uma migração já aplicada deve ser imutável; correções são novas versões. V2 será a primeira tabela de negócio (Targets).

### 4.5. Auditoria compartilhada

```bash
mkdir -p src/main/java/br/com/panelward/shared/{config,persistence}
```

`src/main/java/br/com/panelward/shared/config/JpaConfig.java`:

```java
package br.com.panelward.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing
public class JpaConfig {}
```

`src/main/java/br/com/panelward/shared/persistence/AuditableEntity.java`:

```java
package br.com.panelward.shared.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity {
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
```

`src/main/java/br/com/panelward/shared/persistence/SoftDeletableEntity.java`:

```java
package br.com.panelward.shared.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import java.util.Objects;

@MappedSuperclass
public abstract class SoftDeletableEntity extends AuditableEntity {
    @Column(name = "deleted_at")
    private Instant deletedAt;

    public Instant getDeletedAt() { return deletedAt; }
    public boolean isDeleted() { return deletedAt != null; }

    public void markDeleted(Instant now) {
        Objects.requireNonNull(now, "now");
        if (deletedAt == null) {
            deletedAt = now;
        }
    }
}
```

Não definir ID na base antes do primeiro domínio; evitar abstração que não seja necessária. `@MappedSuperclass` compartilha mapeamentos, não cria tabela própria e não é entidade consultável. As classes concretas operacionais receberão `@SQLRestriction("deleted_at IS NULL")` do Hibernate na etapa 05, e exclusão será `markDeleted(clock.instant())` em transação. `deleteById` continua fazendo exclusão física, por isso não será usado nos serviços. SQL nativo e operações em lote exigem cuidado próprio. Auditing atualiza campos em callbacks de entidades gerenciadas; não cobre automaticamente SQL nativo, bulk updates ou mudanças externas. Testar auditoria e filtragem com Target na etapa 05; nesta etapa não há entidade concreta.

### 4.6. Testes independentes do banco local

`src/test/java/br/com/panelward/PostgresTestConfiguration.java`:

```java
package br.com.panelward;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("pgvector/pgvector:pg16")
            .withDatabaseName("panel_ward_test");
    }
}
```

Spring gerencia start/stop do container como Bean e fornece dados de conexão ao DataSource e Flyway. Não precisamos de `@Testcontainers`/`@Container` nem de porta fixa nesta abordagem. A configuração de teste não entra na aplicação principal. Pode haver um container por contexto distinto em cache (por exemplo RANDOM_PORT vs MOCK).

Nos testes existentes `PanelWardApiApplicationTests` e `StatusEndpointTest`, adicionar imports:

```java
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
```

E adicionar sobre cada classe (preservar `@SpringBootTest`, RANDOM_PORT e todos os métodos):

```java
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
```

Isso é necessário porque o contexto agora inclui persistência. Não permitir que testes de contexto usem o banco real. Não criar URL de banco local em `application-test.yml`; a conexão é fornecida pelo container.

`src/test/java/br/com/panelward/PersistenceInfrastructureTest.java`:

```java
package br.com.panelward;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class PersistenceInfrastructureTest {
    @Autowired
    private DataSource dataSource;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void connectsAndRunsFlyway() throws Exception {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("""
                 SELECT current_database(),
                    EXISTS (SELECT 1 FROM pg_extension WHERE extname = 'vector'),
                    EXISTS (SELECT 1 FROM panel_ward.flyway_schema_history
                            WHERE version = '1' AND success)
                 """);
             var result = statement.executeQuery()) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString(1)).isEqualTo("panel_ward_test");
            assertThat(result.getBoolean(2)).isTrue();
            assertThat(result.getBoolean(3)).isTrue();
        }
    }

    @Test
    @Transactional
    void executesQueryThroughJpa() {
        var result = entityManager.createNativeQuery("SELECT 1").getSingleResult();
        assertThat(((Number) result).intValue()).isEqualTo(1);
    }
}
```

`javax.sql.DataSource` é Java SE; `jakarta.persistence` é Jakarta Persistence. Não trocar `javax.sql` por `jakarta.sql`. O primeiro teste verifica conexão real, identidade do banco descartável, extensão e migração; o segundo confirma que o EntityManager executa consulta via provider JPA. Não prova dirty checking ou auditoria de entidades, que serão testados na etapa 05.

## 5. Comandos e validação local

Todos os comandos abaixo são **propostos**; nenhum foi executado na máquina do desenvolvedor pelo assistente. Começar com os testes isolados (Docker daemon acessível):

```bash
cd ~/Documents/panel-ward/backend
./mvnw dependency:tree
./mvnw clean verify
```

Esperado: quatro testes (dois anteriores + dois novos), sem falhas, container PostgreSQL descartável, V1 aplicada. A primeira execução pode baixar imagens auxiliares. O Mockito warning da etapa 01 pode continuar; tratar na etapa 03.

Para executar o backend local, a partir de `backend`:

```bash
# Somente se ../.env for confiável e sintaticamente compatível com Bash.
set -a
source ../.env
set +a
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

O Docker Compose lê `.env` para interpolação, mas isso não exporta automaticamente as variáveis ao processo Java. Se o arquivo usa sintaxe dotenv que não é Bash, exporte os valores separadamente com aspas apropriadas ou use configuração de execução da IDE; não cole segredos em chats, logs ou comandos com senha literal. Não ativar `set -x`. `.env` precisa estar no `.gitignore`; manter `.env.example` sem credenciais reais.

Em outro terminal:

```bash
curl -i http://127.0.0.1:8080/api/status
curl -i http://127.0.0.1:8080/actuator/health
```

Na raiz do projeto:

```bash
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT version, description, success FROM panel_ward.flyway_schema_history ORDER BY installed_rank;"'
```

Reiniciar a API e verificar que V1 não é reaplicada. `UP` do endpoint Actuator inclui o indicador de DataSource quando configurado; `/api/status` continua didático e não testa o banco. Não interromper o banco se outros processos dependerem dele. Opcionalmente, em ambiente exclusivamente local, parar o db com API rodando, consultar health e restaurar `docker compose start db`, sem apagar o volume.

## 6. Java avançado aplicado

### JDBC, SPI e interfaces

JDBC é uma API padrão de Java para bancos relacionais. `Connection`, `PreparedStatement`, `ResultSet` são interfaces; PostgreSQL JDBC fornece implementações específicas. `DataSource` abstrai a obtenção de conexões, inclusive de um pool. JDBC 4 permite descoberta de drivers por SPI (Service Provider Interface); normalmente não precisamos de `Class.forName("org.postgresql.Driver")`. `PreparedStatement` permite parâmetros vinculados (`?` + setters), evitando concatenar dados em SQL. Não protege automaticamente identificadores dinâmicos.

### AutoCloseable e try-with-resources

Os três recursos do teste são fechados na ordem inversa da declaração, mesmo se ocorrer exceção. O compilador preserva a exceção principal e associa falhas de fechamento como suppressed exceptions. Com Hikari, `Connection.close()` normalmente devolve a conexão lógica ao pool, não encerra a conexão física. Em código transacional Spring, preferir APIs gerenciadas (EntityManager/JdbcTemplate/DataSourceUtils) para participar da transação existente; abrir conexão diretamente é apropriado neste teste diagnóstico sem transação.

### Instant e herança de mapeamento

`Instant` representa um instante na linha do tempo (UTC), enquanto `LocalDate` representa uma data de calendário sem hora. `timestamptz` armazena um instante, não o fuso original; `date` serve para data de reunião. A anotação `@MappedSuperclass` compartilha colunas sem criar uma tabela de superclasse. JPA usa acesso por campo quando o mapeamento é definido nos campos; manter consistência na classe concreta.

### Generics, proxies e transações

O EntityManager injetado por `@PersistenceContext` normalmente é uma referência compartilhada/proxy do Spring, que delega ao contexto associado à transação. EntityManager real não deve ser compartilhado entre threads. `@Transactional` usa interceptação por proxy em serviços gerenciados; autochamada não passa pelo proxy padrão. Propagação padrão REQUIRED participa de uma transação existente ou cria outra se necessário. Por padrão RuntimeException/Error causam rollback; checked exceptions não necessariamente. Transação não equivale a sincronização de threads.

## 7. Conceitos Spring e persistência

### Fluxo e responsabilidades

Controller → Service transacional → Spring Data Repository (etapa 05) → EntityManager → Hibernate → JDBC → HikariCP → PostgreSQL. Flyway atua no startup, fora do fluxo normal de requisição. Jakarta Persistence (JPA) define o contrato; Hibernate implementa e traduz estado/consultas em SQL; Spring Data JPA cria repositórios e integra com Spring. Hikari administra conexões físicas; o driver fala o protocolo do PostgreSQL.

### Connection pooling

Abrir conexão física exige rede, autenticação e recursos do servidor. Pool reaproveita conexões, limita concorrência e define tempo de espera. `maximum-pool-size=5` é um ponto inicial de desenvolvimento, não uma recomendação universal para produção. `connection-timeout=5000` limita espera para obter conexão do pool, não a duração da consulta. Conexões devem ser devolvidas rapidamente; transações longas ocupam recursos. Não escolher pool com base apenas no número de threads.

### Persistence Context e identidade

- Transient/new: objeto novo, não associado ao contexto.
- Managed: associado; alterações em estado persistente são rastreadas.
- Detached: foi gerenciado, mas não está mais associado.
- Removed: marcado para exclusão física via JPA; diferente de soft delete.

Em um contexto, uma identidade persistente normalmente tem uma única instância gerenciada. O cache de primeiro nível é o próprio contexto, não Redis nem cache global. `persist` torna nova entidade gerenciada; `merge` retorna uma instância gerenciada copiando estado, sem tornar necessariamente o objeto original gerenciado. `find` pode retornar entidade já presente no contexto.

### Dirty checking, flush, commit e rollback

Exemplo conceitual futuro: dentro de um service transacional, carregar Target, chamar `target.changeValue(...)` e retornar DTO. Não é necessário `save` para uma entidade já gerenciada; Hibernate detecta mudanças no flush. Flush sincroniza SQL pendente, pode ocorrer antes de consultas ou no commit e não confirma transação. Commit confirma; rollback reverte alterações no banco ainda não confirmadas, mas não restaura automaticamente o estado de objetos Java já modificados. `open-in-view: false` evita manter o contexto aberto durante a renderização HTTP; materializar DTO dentro da transação. N+1 e lazy loading serão estudados com entidades reais.

### Flyway

Arquivos V1, V2... são aplicados em ordem de versão; o histórico registra checksums e resultados. Não editar uma versão aplicada para contornar erro de checksum. A V1 desta etapa garante a extensão; não há tabelas de negócio ainda. PostgreSQL suporta transações para muitas instruções DDL, mas não todas. Em produção, role de migração e role de runtime devem ser segregadas.

## 8. Validações

| Cenário | Esperado | Observado |
|---|---|---|
| Build anterior | 2 testes e JAR | Confirmado pelo log de 14/12/2026 |
| Novo build | 4 testes e JAR | Pendente |
| Conexão JDBC descartável | panel_ward_test | Pendente |
| Flyway | V1 success | Pendente |
| pgvector | ativo em teste | Pendente |
| EntityManager | SELECT 1 | Pendente |
| API local | status 200 | Pendente |
| Actuator | UP com DB conectado | Pendente |
| Restart | sem reaplicar V1 | Pendente |
| Auditoria e soft delete reais | testes com Target | Etapa 05 |

## 9. Diagnóstico de falhas

- Connection refused: confirmar compose ps, mapeamento de porta e host.
- Password authentication failed: verificar credenciais e lembrar que alterar `.env` não altera automaticamente a senha da role em volume existente.
- No suitable driver / datasource URL: verificar dependência e profile local, ou import da configuração de teste.
- Unsupported Database: confirmar módulo flyway-database-postgresql.
- Non-empty schema without history: investigar objetos preexistentes; não habilitar baseline automaticamente.
- Permission denied: revisar privilégios da role de migração; não usar superusuário em produção.
- Docker unavailable: confirmar `docker info` no mesmo usuário que executa Maven; não usar sudo Maven nem alterar permissões do socket indiscriminadamente.
- Mockito agent: aviso conhecido, sem falha no build anterior; tratamento na etapa 03.

## 10. Exercícios

1. Qual a diferença entre devolver conexão ao Hikari e fechar conexão física?
2. Por que `ddl-auto: update` não é nossa estratégia de migração?
3. Uma alteração em entidade detached gera UPDATE automaticamente?
4. Flush significa que a transação foi confirmada?
5. Por que não se deve executar os testes no banco usado pela aplicação local?
6. Por que @MappedSuperclass não cria uma tabela? @SQLRestriction impediria deleteById físico?
7. Compare `java.time.Instant` com `LocalDate` para auditoria e data de reunião.
8. Experimento: observe o histórico após dois startups. Compare `dependency:tree` antes/depois da inclusão de JPA.

## 11. Checklist

- [ ] Confirmar ausência de conflito com tabelas/scripts existentes.
- [ ] Adicionar dependências e configs sem credenciais.
- [ ] Criar V1 e classes-base de auditoria.
- [ ] Adaptar os dois testes anteriores e criar teste de persistência.
- [ ] Executar clean verify e validar container isolado.
- [ ] Validar API local, health e histórico de migrações.
- [ ] Registrar evidências e dúvidas.

## 12. Versionamento e próxima etapa

Revisar `git status` e `git diff`; conferir `.env` ignorado e não versionar `target/`. Após validar, adicionar arquivos de código e documentação e fazer commit `feat: configure PostgreSQL persistence and Flyway`. Próxima etapa: infraestrutura HTTP, ProblemDetail, CORS, OpenAPI, logging, testes MVC e Mockito Java Agent. Não iniciar CRUD até a fundação estar validada.

## 13. Referências

- https://docs.spring.io/spring-boot/4.1/how-to/data-initialization.html
- https://docs.spring.io/spring-boot/4.1/reference/testing/testcontainers.html
- https://java.testcontainers.org/modules/databases/postgres/
- https://docs.spring.io/spring-data/jpa/reference/4.1/auditing.html
- https://documentation.red-gate.com/flyway/flyway-concepts/migrations
- https://docs.oracle.com/en/java/javase/21/docs/api/java.sql/java/sql/package-summary.html
