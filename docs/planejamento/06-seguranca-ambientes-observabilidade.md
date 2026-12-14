# Segurança, Ambientes e Observabilidade — Sistema de Gestão e Indicadores da Ala (Etapa 6)

> Revisão 2 — baseline Java + Spring Boot | 12/12/2026

## 1. Matriz de Controle de Acesso (RBAC — MVP Local vs. Pré-Deploy)

Para manter o foco na construção dos CRUDs e gráficos em Java sem atrito inicial, o sistema operará em dois estados controlados por configuração (`app.auth.enabled`):

* **Fase Atual (`Local` — `app.auth.enabled = false`):** Todos os endpoints operam abertos (`permitAll()` somente no perfil local isolado), permitindo testar diretamente no Swagger UI e no Angular sem necessidade de login.

* **Fase Pré-Deploy (`Staging` e `Production` — `app.auth.enabled = true`):** Ativação do Spring Security com OAuth2 Resource Server e JWT e aplicação da matriz de perfis abaixo:

| Recurso / Módulo | Bispado (Admin) | Secretário da Ala | Líder de Organização | 
| ----- | ----- | ----- | ----- | 
| **Dashboard (`Gauges`)** | Leitura completa | Leitura completa | Leitura (exceto Jejum/Recomendações) | 
| **Metas (`Targets`)** | Criar, Ler, Editar, Excluir | Criar, Ler, Editar | Apenas Ler | 
| **Discursantes (`Speakers`)** | Criar, Ler, Editar, Excluir, PDF | Criar, Ler, Editar, Excluir, PDF | Apenas Ler | 
| **Sacramental (`Sacraments`)** | Criar, Ler, Editar, Excluir | Criar, Ler, Editar, Excluir | Apenas Ler | 
| **Batismos (`Baptisms`)** | Criar, Ler, Editar, Excluir | Criar, Ler, Editar, Excluir | Criar e Ler (da própria organização) | 
| **Membros (`FollowUps` - Part./Ret.)** | Criar, Ler, Editar, Excluir | Criar, Ler, Editar, Excluir | Apenas Ler | 
| **Recomendações (`FollowUps`)** | Criar, Ler, Editar, Excluir | Criar, Ler, Editar | Sem acesso | 
| **Ofertas de Jejum (`Fastings`)** | Criar, Ler, Editar, Excluir | Criar, Ler, Editar | Sem acesso | 
| **Atas e Chat IA (Fases 2 e 3)** | Acesso completo | Acesso completo | Leitura de atas públicas | 

## 2. Checklist de Segurança e Adequação à LGPD

### Gestão de Variáveis Sensíveis e Segredos

* **Nunca commitar credenciais:** Manter `application-local.yml` com senhas locais apenas de exemplo e bloquear arquivos `.env` no `.gitignore`.

* **Ambiente Local:** Exportar variáveis de ambiente ou carregar um arquivo `.env` ignorado pelo Git (Spring Boot não carrega `.env` automaticamente). Usar `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e, futuramente, `GEMINI_API_KEY`, `OPENROUTER_API_KEY`, `GOOGLE_DRIVE_CREDENTIALS`, `WHATSAPP_TOKEN`. Manter apenas `.env.example` sem segredos reais.

* **Ambiente de Produção:** Injetar todos os segredos via variáveis de ambiente do servidor/container ou cofre de chaves (AWS Secrets Manager / Azure Key Vault), incluindo a chave de assinatura do token (`JWT_SECRET` com no mínimo 256 bits aleatórios se adotado HS256; não guardar no repositório).

### Proteção da API (Spring Security / Spring MVC) e Frontend (Angular)

* **Política de CORS Estrita:** Configurar `CorsConfigurationSource` integrado ao `SecurityFilterChain` liberando exclusivamente `http://localhost:4200` no ambiente local e o domínio HTTPS oficial em produção.

* **Validação de Entrada e Prevenção de Injeção:**

  * Validar todos os `Schemas` (`record` DTOs) na borda dos controllers usando Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@NotNull`, `@Min`, `@Max`) (bloqueando valores negativos, meses fora de `1..12` e strings vazias).

  * Utilizar exclusivamente consultas parametrizadas via Spring Data JPA / JPQL (nunca concatenar strings em queries SQL manuais).

  * Sanitizar valores dinâmicos (`{{nome}}`, `{{tema}}`) antes de injetá-los no template HTML do convite para evitar *HTML Injection* durante a geração do PDF.

* **Rate Limiting:** Configurar um filtro `OncePerRequestFilter` com Bucket4j e limites configuráveis para limitar requisições por IP/usuário, especialmente nos endpoints de geração de PDF (`/api/speakers/{id}/invitation/pdf`) e, futuramente, nas chamadas de IA (`/api/chat/ask`) para evitar consumo indevido de cota.

* **Armazenamento de Sessão (Pré-Deploy):** Utilizar `PasswordEncoder` do Spring Security (BCrypt ou Argon2id com parâmetros calibrados) para hash de senhas e armazenar o *Refresh Token* em cookie `HttpOnly`, `Secure` e `SameSite=Strict`.

### Pontos de Atenção de Privacidade (LGPD)

* **Minimização de Dados Pessoais:** Armazenar apenas o nome necessário nas tabelas `baptisms` e `speakers`, evitando coletar CPF, endereço ou telefone sem finalidade explícita no sistema.

* **Segregação de Dados Sensíveis:** Informações financeiras (`fastings`), recomendações do templo (`follow_ups`) e listas de presença (`sacraments.presents`/`faults`) devem trafegar exclusivamente via HTTPS em produção e respeitar a restrição de perfis da matriz RBAC.

* **Anonimização em Logs:** Configurar os logs da aplicação para **nunca** registrar o payload completo de requisições que contenham nomes de membros, valores de ofertas de jejum ou conteúdo das atas de reunião.

## 3. Ambientes e Esteira de CI/CD

### Separação de Ambientes

| Aspecto | `Local` (Desenvolvimento) | `Homologação` (Staging) | `Produção` (Production) | 
| ----- | ----- | ----- | ----- | 
| **Execução** | Postgres no Docker + API (`./mvnw spring-boot:run -Dspring-boot.run.profiles=local` (DevTools opcional)) e Angular (`ng serve`) na máquina | Containers Docker completos (API + Web + DB isolado) | Containers Docker com proxy reverso (Nginx/Caddy) e SSL | 
| **Autenticação** | Desativada (`app.auth.enabled = false`) | Ativada (`app.auth.enabled = true`) | Ativada (`app.auth.enabled = true`) | 
| **Banco de Dados** | PostgreSQL local com dados de teste | PostgreSQL isolado com dados fictícios | PostgreSQL com backup automatizado diário (`pg_dump`) | 
| **Integrações** | Mocks locais / Offline | Chaves de teste (Sandbox) | Chaves de produção | 

### Etapas Mínimas da Esteira (GitHub Actions)

1. **Lint e Formatação:**

   * Backend: `./mvnw spotless:check` (plugin Spotless configurado no POM)

   * Frontend: `npm run lint` (ESLint / Angular ESLint)

2. **Build e Testes Automatizados:**

   * Backend: `./mvnw -B verify` (JUnit, Mockito, MockMvc e Testcontainers; Surefire/Failsafe configurados) (validando regras críticas nos Services, como o arredondamento inteiro da meta mensal de batismos, o cálculo de `ultima_vez`/`vez_no_ano` e o bloqueio de metas duplicadas).

   * Frontend: `npm run build -- --configuration production`

3. **Validação de Migrações:** Subir PostgreSQL/pgvector descartável, aplicar migrações Flyway e iniciar o contexto com `ddl-auto=validate`; testar constraints, índices e consultas. Não há equivalência automática completa entre o modelo e o histórico SQL.

4. **Build de Imagem e Deploy:** Gerar imagens Docker da API e do Angular; publicar automaticamente em `staging` ao fazer merge na branch `develop` e promover para `production` via aprovação manual na branch `main`.

## 4. Observabilidade Mínima

### Padrão de Logs Estruturados

Adotar **SLF4J + Logback** com logging estruturado do Spring Boot (`logging.structured.format.console=ecs` em produção), configurado para emitir logs estruturados em JSON contendo campos padronizados:

* `Timestamp`, `Level` (`INFO`, `WARN`, `ERROR`), `CorrelationId` (identificador único por requisição HTTP), `Module` (ex.: `Targets`, `Sacraments`), `Endpoint`, `StatusCode` e `ElapsedMs`.

* No ambiente `Local`, exibir os logs formatados no terminal para facilitar o aprendizado e a depuração das queries SQL geradas pelo Hibernate, sem valores de parâmetros sensíveis.

### Métricas de Saúde e Alertas Críticos (Dia 1 em Produção)

* **Health Check Endpoint:** Usar Spring Boot Actuator em `/actuator/health` com indicador de DataSource e Micrometer para métricas; expor detalhes e `/actuator/prometheus` apenas na rede de monitoramento autorizada.

* **Alertas Essenciais:**

  1. **Indisponibilidade do Banco:** Disparar alerta imediato se `/actuator/health` retornar status diferente de `200 Healthy` por mais de 1 minuto.

  2. **Erro de Aplicação (`HTTP 5xx`):** Alertar quando a taxa de respostas `500` ultrapassar 1% das requisições em uma janela de 5 minutos.

  3. **Degradação de Performance:** Alertar se o tempo de resposta (P95) dos endpoints de gráficos e medidores (`/api/dashboard/gauges`, `/api/sacraments`) exceder 500 ms.

  4. **Falha de Integração (Fase 3):** Alertar caso tanto a API principal do Gemini quanto o fallback do OpenRouter falhem na mesma requisição de chat.

---

## 5. Configuração e critérios técnicos Java

### Perfis e isolamento local

`application.yml`: padrões seguros, `app.auth.enabled=true`, `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`. `application-local.yml`: permite `app.auth.enabled=false` apenas com perfil `local`, `server.address=127.0.0.1`, banco local e dados de teste. Não publicar a porta do banco em interfaces externas (usar `127.0.0.1:5432:5432`). Falhar no startup se auth estiver desabilitada em `staging` ou `prod`; não usar `local` no deploy. A propriedade customizada precisa ser implementada e validada pela aplicação.

### Pré-deploy — autenticação e autorização

* Implementar emissão e validação de access JWT de curta duração com issuer/audience/expiração verificados e Spring Security Resource Server; refresh token opaco, rotativo e revogável, hash no banco e cookie `HttpOnly`, `Secure`, `SameSite=Strict`. Logout revoga o refresh e sua família; definir estratégia de revogação antecipada do access token ou aceitar sua expiração curta. Evitar tokens em localStorage.
* Não desabilitar CSRF indiscriminadamente: endpoints que usam cookies (refresh/logout) devem ter proteção CSRF e verificação de origem. HTTPS obrigatório em produção.
* Autorizar no servidor por método e por recurso. Perfis: `ADMIN`, `SECRETARY`, `ORGANIZATION_LEADER`. O dashboard e endpoints agregados devem filtrar indicadores proibidos no backend, inclusive em exports e chat; restringir batismos de líder à sua organização. Novas migrações para roles, associação à organização e sessões/refresh tokens são obrigatórias antes do deploy. Cadastro não concede privilégio automaticamente.
* Manter Swagger UI e documentação desabilitados ou protegidos em produção. Rate limiter deve usar identidade autenticada ou IP confiável (não confiar em cabeçalhos de proxy arbitrários), com limites e timeout para PDF e chat; em múltiplas réplicas, avaliar armazenamento compartilhado.

### Testes e observabilidade

* Unitários: JUnit/Mockito para cálculos e validações. HTTP: MockMvc para status, contratos e autorização. Integração: Testcontainers com imagem `pgvector/pgvector:pg16`, Flyway e PostgreSQL real; testar soft delete e unicidade concorrente.
* Gerar `correlationId` em filtro, validar identificadores recebidos e inserir no MDC; limpar MDC ao finalizar a requisição. Evitar dados pessoais, tokens e payloads completos nos logs.
* Actuator/Micrometer: `http.server.requests`, latência p95, taxa 5xx, pool JDBC e health. Prometheus e alertas são previstos para produção, não exigidos no MVP.
* Dados de filiação e participação religiosa merecem proteção reforçada; não enviar listas nominais, atas ou dados financeiros para serviços externos antes de definir autorização, finalidade, retenção e controles de acesso. Os backups devem ser protegidos e restauração testada.

Referências: [logging do Spring Boot](https://docs.spring.io/spring-boot/reference/features/logging.html), [Spring Security](https://docs.spring.io/spring-security/reference/), [Actuator](https://docs.spring.io/spring-boot/reference/actuator/).
