# Etapa 01 — Spring Boot e Maven

- Status: em execução — roteiro e código propostos; execução local pendente.
- Data: 2026-12-12
- Backlog: T-01
- Commit: não realizado.

## 1. Objetivo
Gerar backend Maven com Java 21 e Spring Boot 4.1.3, iniciar servidor local, criar endpoint REST com injeção por construtor e testar via HTTP real. Produzir um JAR executável. Sem conexão ao banco nesta etapa.

## 2. Pré-requisitos e decisões
- Java 21 informado; verificar JDK efetivo no Wrapper.
- Manter Compose existente, não tocar no banco.
- Spring Boot 4.1.3: patch estável da linha 4.1 definida na arquitetura. Maven Wrapper para fixar distribuição Maven, sem Maven global.
- `br.com.panelward` e `PanelWardApiApplication`: nomes propostos para acompanhar o repositório panel-ward, divergindo do pacote anterior `br.com.projetoala`. Escolha não obrigatória; se manter pacote antigo, ajustar todos os caminhos/imports consistentemente.
- Web MVC, Validation, Actuator. Adiar JPA, Flyway, Security e Lombok. Usar apenas loopback e dados fictícios; não publicar sem autenticação.

## 3. Geração do projeto
A partir da raiz. Verificar se `backend/` não contém arquivos que precisem ser preservados. Comandos sugeridos, não executados pelo assistente.

```bash
cd ~/Documents/panel-ward
curl --fail --show-error --location \
  https://start.spring.io/starter.zip \
  -d type=maven-project \
  -d language=java \
  -d bootVersion=4.1.3 \
  -d baseDir=backend \
  -d groupId=br.com.panelward \
  -d artifactId=panel-ward-api \
  -d name=panel-ward-api \
  -d packageName=br.com.panelward \
  -d packaging=jar \
  -d javaVersion=21 \
  -d dependencies=web,validation,actuator \
  -o /tmp/panel-ward-api.zip
# Somente se curl retornar sucesso:
unzip -n /tmp/panel-ward-api.zip -d .
cd backend
chmod +x mvnw
./mvnw --version
```

`curl -d` envia campos ao gerador; `--fail` falha em HTTP 4xx/5xx. `unzip -n` não sobrescreve arquivos. Se a versão não estiver disponível no gerador, consultar https://start.spring.io/ antes de continuar; não mudar a linha arbitrariamente. Alternativa: interface web com os mesmos parâmetros e configuração YAML.

## 4. Implementação

### 4.1 Configuração local
Substituir `src/main/resources/application.properties` pelo arquivo `application.yml` (não manter ambos com chaves conflitantes):

```yaml
spring:
  application:
    name: panel-ward-api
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

Loopback impede acesso direto por interfaces externas. Health nesta etapa não verifica PostgreSQL, pois ainda não há datasource. Perfis específicos serão introduzidos na etapa 02.

### 4.2 Classe principal (gerada)
`src/main/java/br/com/panelward/PanelWardApiApplication.java`

```java
package br.com.panelward;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PanelWardApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(PanelWardApiApplication.class, args);
    }
}
```

### 4.3 Endpoint didático
A partir de `backend/`:

```bash
mkdir -p src/main/java/br/com/panelward/shared/health/{controller,service,schema}
```

`src/main/java/br/com/panelward/shared/health/schema/StatusResponse.java`

```java
package br.com.panelward.shared.health.schema;

public record StatusResponse(String application, String status) {}
```

`src/main/java/br/com/panelward/shared/health/service/StatusService.java`

```java
package br.com.panelward.shared.health.service;

import br.com.panelward.shared.health.schema.StatusResponse;
import org.springframework.stereotype.Service;

@Service
public class StatusService {
    public StatusResponse getStatus() {
        return new StatusResponse("panel-ward-api", "UP");
    }
}
```

`src/main/java/br/com/panelward/shared/health/controller/StatusController.java`

```java
package br.com.panelward.shared.health.controller;

import br.com.panelward.shared.health.schema.StatusResponse;
import br.com.panelward.shared.health.service.StatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/status")
public class StatusController {
    private final StatusService service;

    public StatusController(StatusService service) {
        this.service = service;
    }

    @GetMapping
    public StatusResponse getStatus() {
        return service.getStatus();
    }
}
```

Separação controller/service é didática aqui; um endpoint trivial não exige uma camada adicional em produção. Não há repositório ou entidade porque não há persistência. `/api/status` é diagnóstico de desenvolvimento, não substitui Actuator nem é contrato de negócio original.

### 4.4 Teste HTTP de integração
Manter o teste de contexto gerado. Criar `src/test/java/br/com/panelward/StatusEndpointTest.java`:

```java
package br.com.panelward;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StatusEndpointTest {
    @LocalServerPort
    private int port;

    @Test
    void returnsApplicationStatus() throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + port + "/api/status"))
                .GET()
                .build();
        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue("Content-Type"))
                    .hasValueSatisfying(value -> assertThat(value).startsWith("application/json"));
            assertThat(response.body()).contains("panel-ward-api", "UP");
        }
    }
}
```

O teste usa servidor real em porta aleatória, cliente HTTP do Java 21, JUnit e AssertJ do starter de testes gerado. O corpo é validado superficialmente por substrings neste primeiro teste; na etapa 03 vamos validar campos JSON e contratos de erro precisamente.

## 5. Comandos sugeridos e resultados esperados

```bash
./mvnw spring-boot:run
```

Em outro terminal:

```bash
curl -i http://127.0.0.1:8080/api/status
curl -i http://127.0.0.1:8080/actuator/health
```

Esperado: HTTP 200; `{"application":"panel-ward-api","status":"UP"}` e `{"status":"UP"}` (ordem de propriedades irrelevante). Encerrar com Ctrl+C antes de executar o JAR na mesma porta.

```bash
./mvnw dependency:tree
./mvnw help:effective-pom
./mvnw clean verify
javap -c -v target/classes/br/com/panelward/PanelWardApiApplication.class
jar tf target/panel-ward-api-0.0.1-SNAPSHOT.jar | head -35
java -jar target/panel-ward-api-0.0.1-SNAPSHOT.jar
```

`clean` remove artefatos de build de `target`, não dados do banco; `verify` executa fases anteriores, inclusive testes e package. Nome do JAR depende da versão gerada no POM. `javap` deve mostrar major version 65 para Java 21. `jar tf` lista classes e libs do JAR. Nenhuma saída foi observada ainda.

## 6. Conceitos Java avançados

### Compilação, bytecode e classloading
`javac` compila fonte em `.class`. JVM carrega classes sob demanda, liga (verificação, preparação, resolução conforme necessário) e inicializa classes quando necessário. Código pode começar interpretado e ser compilado pelo JIT. Classpath é conjunto de locais de busca de classes e recursos; não é a lista de beans. `javap -c -v` permite verificar o bytecode e metadados. Um JAR Boot é repacotado com launcher, `BOOT-INF/classes` e `BOOT-INF/lib`, ao contrário de um JAR comum que pode exigir classpath externo.

### Anotações, metadados e reflexão
Anotações descrevem metadados, não executam comportamento por si. Retenção SOURCE (somente fonte), CLASS (classfile, não disponível via reflexão comum), RUNTIME (acessível em runtime). Spring combina leitura de metadados de classfiles (p.ex. ASM, evitando carregar todas as classes), reflexão e outras APIs para detectar componentes e instanciar/configurar objetos. `@Service` sem o mecanismo Spring não cria um objeto automaticamente.

Experimento em jshell:
```java
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME) @interface Marker {}
@Marker class Example {}
Example.class.isAnnotationPresent(Marker.class);
```
Esperado: true. Trocar RUNTIME por CLASS e redefinir as classes em uma sessão nova; esperado false.

### Records
`StatusResponse` tem componentes finais, acessores `application()` e `status()`, construtor canônico e implementações de equals/hashCode/toString. Imutabilidade rasa: um componente que referencia lista mutável ainda permite alterações à lista. Strings são imutáveis; este DTO é adequado. Jackson converte o DTO em JSON; record não faz serialização HTTP sozinho.

## 7. Spring e Maven

### Maven
POM define coordenadas (groupId, artifactId, version), dependências e plugins. Parent Spring Boot fornece defaults, dependency management com BOM e configuração de plugins. BOM não instala dependências sozinho; controla versões de dependências declaradas ou transitivas. Starter agrega dependências coerentes. Escopos compile (default), runtime, test, provided definem classpaths. Wrapper baixa a distribuição Maven indicada em `.mvn/wrapper/maven-wrapper.properties`; não instala JDK.

Lifecycle default: validate → compile → test → package → verify → install → deploy (fases selecionadas). `install` publica no repositório local Maven, não faz deploy do servidor. `spring-boot:run` é goal de plugin, não fase. `dependency:tree` mostra transitividade; `help:effective-pom` mostra configuração resultante de herança e defaults.

### IoC, DI, beans e ApplicationContext
IoC: o container controla criação, ligação e ciclo de vida de objetos. DI por construtor: a dependência chega de fora, visível e obrigatória; `final` evita reatribuição. Não é preciso `@Autowired` em construtor único. `@SpringBootApplication` reúne configuração Boot, auto-configuração e component scanning a partir do pacote da classe principal. O Spring registra definições de beans e resolve dependências; `ApplicationContext` fornece recursos, ambiente, eventos e acesso a beans. Singleton padrão é por container e por definição, não singleton global da JVM; não implica thread safety. `StatusService` é stateless.

Auto-configuração é diferente de scanning: configura infraestrutura condicionalmente com base em dependências, propriedades e beans existentes. Web MVC no classpath permite configurar servidor Tomcat, DispatcherServlet e conversores JSON. `./mvnw spring-boot:run -Dspring-boot.run.arguments=--debug` mostra relatório de condições; não habilitar debug com dados reais.

Ciclo conceitual: main → SpringApplication → prepara Environment/contexto → registra definições → processa configuração → cria e injeta beans → inicializa servidor → aplicação pronta. Em HTTP: Tomcat → DispatcherServlet → controller → service → DTO → conversor Jackson → resposta JSON.

## 8. Validações
| Cenário | Comando | Esperado | Observado |
|---|---|---|---|
| JDK efetivo | ./mvnw --version | Java 21 | pendente |
| Startup | ./mvnw spring-boot:run | porta 8080 local | pendente |
| Status HTTP | curl | 200 e JSON | pendente |
| Actuator | curl | UP | pendente |
| Testes e pacote | ./mvnw clean verify | BUILD SUCCESS | pendente |
| JAR | java -jar ... | servidor inicia | pendente |

## 9. Problemas e limitações
Não foi possível executar no computador do desenvolvedor. Se porta 8080 ocupada, diagnosticar com `ss -ltnp` e ajustar porta se necessário; não matar processos arbitrariamente. Se Wrapper usar JDK diferente, ajustar JAVA_HOME/PATH e repetir a verificação. Caso falhe download, confirmar release e disponibilidade no Initializr. Não adicionar datasource até etapa 02.

## 10. Exercícios
1. Remover temporariamente `@Service`, reiniciar e observar a falha de resolução de dependência; restaurar depois.
2. Mover temporariamente o service para fora do pacote escaneado, ajustar import e observar o resultado; restaurar.
3. Inspecionar `dependency:tree` e identificar quem traz Tomcat e Jackson.
4. Explicar diferença entre bean Spring, instância Java e classe carregada.
5. Por que `final` em campo do controller não torna automaticamente o objeto referenciado thread-safe?

## 11. Checklist e versionamento
- [ ] Projeto gerado e POM revisado.
- [ ] Java 21 no Wrapper.
- [ ] Endpoint e Actuator testados.
- [ ] Testes e JAR verificados.
- [ ] Exercícios realizados.
- [ ] Registro atualizado com resultados efetivos e commit.

Depois de validar, na raiz: `git status`, revisar arquivos e segredos, `git add backend docs/implementacao/00-diagnostico-ambiente.md docs/implementacao/01-spring-boot-maven.md` e `git commit -m "feat: bootstrap Spring Boot backend"` (somente se docs estiverem nesses caminhos e o repositório existir). Não adicionar `.env` nem `target/`.

## 12. Próxima etapa
JDBC, HikariCP, Hibernate, JPA, Flyway e verificação do schema existente. Não apagar o volume do banco.

## 13. Referências
- https://start.spring.io/
- https://spring.io/blog/2026/11/20/spring-boot-4-1-3-available-now/
- https://docs.spring.io/spring-boot/4.1/system-requirements.html
- https://docs.spring.io/spring-boot/4.1/tutorial/first-application/index.html
- https://maven.apache.org/guides/introduction/introduction-to-the-lifecycle.html
- https://docs.spring.io/spring-framework/reference/core/beans.html
- https://docs.oracle.com/en/java/javase/21/docs/specs/jvms/jvms-5.html


## Registro de validação — 14/12/2026

Evidência fornecida pelo desenvolvedor: `./mvnw --version && ./mvnw clean verify` executado em `backend/`. Java 21.0.13.1 (Eclipse Adoptium), Maven 3.10.3, Spring Boot 4.1.3, Tomcat 11.0.27. Compilação de 4 fontes e 2 fontes de teste, release 21. `StatusEndpointTest` e `PanelWardApiApplicationTests`: 2 testes, 0 falhas, 0 erros, 0 ignorados. Tomcat iniciou na porta aleatória 42221 para teste HTTP; JAR executável repacotado em `target/panel-ward-api-0.0.1-SNAPSHOT.jar`. BUILD SUCCESS em 5,584 s.

Aviso não bloqueante: Mockito carregou Byte Buddy dinamicamente; configurar Java Agent explícito na etapa 03. As mensagens de busca de configuração são informativas, pois a classe principal foi encontrada. O checklist interativo foi marcado integralmente pelo desenvolvedor; o log não demonstra isoladamente a execução manual do JAR, curl do Actuator ou exercícios. Build e teste HTTP automatizado confirmados; demais itens marcados pelo usuário, sem log individual. Commit não verificado. Etapa 01 liberada para avançar.
