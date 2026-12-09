# Segurança, Ambientes e Observabilidade — Sistema de Gestão e Indicadores da Ala (Etapa 6)

## 1. Matriz de Controle de Acesso (RBAC — MVP Local vs. Pré-Deploy)

Para manter o foco na construção dos CRUDs e gráficos em C# sem atrito inicial, o sistema operará em dois estados controlados por configuração (`Auth:Enabled`):

* **Fase Atual (`Local` — `Auth:Enabled = false`):** Todos os endpoints operam abertos (`AllowAnonymous`), permitindo testar diretamente no Swagger/Scalar e no Angular sem necessidade de login.

* **Fase Pré-Deploy (`Staging` e `Production` — `Auth:Enabled = true`):** Ativação do middleware JWT Bearer no ASP.NET Core e aplicação da matriz de perfis abaixo:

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

* **Nunca commitar credenciais:** Manter `appsettings.Development.json` com senhas locais apenas de exemplo e bloquear arquivos `.env` no `.gitignore`.

* **Ambiente Local (`.NET User Secrets`):** Utilizar `dotnet user-secrets` no projeto `ProjetoAla.Api` para armazenar a *Connection String* do PostgreSQL e, nas fases futuras, as chaves `Gemini:ApiKey`, `OpenRouter:ApiKey`, `GoogleDrive:Credentials` e `WhatsApp:Token`.

* **Ambiente de Produção:** Injetar todos os segredos via variáveis de ambiente do servidor/container ou cofre de chaves (AWS Secrets Manager / Azure Key Vault), incluindo a chave de assinatura do token (`Jwt:SecretKey` com no mínimo 256 bits).

### Proteção da API (ASP.NET Core) e Frontend (Angular)

* **Política de CORS Estrita:** Configurar `builder.Services.AddCors()` liberando exclusivamente `http://localhost:4200` no ambiente local e o domínio HTTPS oficial em produção.

* **Validação de Entrada e Prevenção de Injeção:**

  * Validar todos os `Schemas` (`record` DTOs) na borda dos controllers usando `DataAnnotations` ou *FluentValidation* (bloqueando valores negativos, meses fora de `1..12` e strings vazias).

  * Utilizar exclusivamente consultas parametrizadas via EF Core / LINQ (nunca concatenar strings em queries SQL manuais).

  * Sanitizar valores dinâmicos (`{{nome}}`, `{{tema}}`) antes de injetá-los no template HTML do convite para evitar *HTML Injection* durante a geração do PDF.

* **Rate Limiting:** Configurar o middleware nativo `AddRateLimiter()` do .NET para limitar requisições por IP/usuário, especialmente nos endpoints de geração de PDF (`/api/speakers/{id}/invitation/pdf`) e, futuramente, nas chamadas de IA (`/api/chat/ask`) para evitar consumo indevido de cota.

* **Armazenamento de Sessão (Pré-Deploy):** Utilizar `IPasswordHasher<User>` do ASP.NET Core Identity para hash de senhas e armazenar o *Refresh Token* em cookie `HttpOnly`, `Secure` e `SameSite=Strict`.

### Pontos de Atenção de Privacidade (LGPD)

* **Minimização de Dados Pessoais:** Armazenar apenas o nome necessário nas tabelas `baptisms` e `speakers`, evitando coletar CPF, endereço ou telefone sem finalidade explícita no sistema.

* **Segregação de Dados Sensíveis:** Informações financeiras (`fastings`), recomendações do templo (`follow_ups`) e listas de presença (`sacraments.presents`/`faults`) devem trafegar exclusivamente via HTTPS em produção e respeitar a restrição de perfis da matriz RBAC.

* **Anonimização em Logs:** Configurar os logs da aplicação para **nunca** registrar o payload completo de requisições que contenham nomes de membros, valores de ofertas de jejum ou conteúdo das atas de reunião.

## 3. Ambientes e Esteira de CI/CD

### Separação de Ambientes

| Aspecto | `Local` (Desenvolvimento) | `Homologação` (Staging) | `Produção` (Production) | 
| ----- | ----- | ----- | ----- | 
| **Execução** | Postgres no Docker + API (`dotnet watch`) e Angular (`ng serve`) na máquina | Containers Docker completos (API + Web + DB isolado) | Containers Docker com proxy reverso (Nginx/Caddy) e SSL | 
| **Autenticação** | Desativada (`Auth:Enabled = false`) | Ativada (`Auth:Enabled = true`) | Ativada (`Auth:Enabled = true`) | 
| **Banco de Dados** | PostgreSQL local com dados de teste | PostgreSQL isolado com dados fictícios | PostgreSQL com backup automatizado diário (`pg_dump`) | 
| **Integrações** | Mocks locais / Offline | Chaves de teste (Sandbox) | Chaves de produção | 

### Etapas Mínimas da Esteira (GitHub Actions)

1. **Lint e Formatação:**

   * Backend: `dotnet format --verify-no-changes`

   * Frontend: `npm run lint` (ESLint / Angular ESLint)

2. **Build e Testes Automatizados:**

   * Backend: `dotnet build --configuration Release` e `dotnet test` (validando regras críticas nos Services, como o arredondamento inteiro da meta mensal de batismos, o cálculo de `ultima_vez`/`vez_no_ano` e o bloqueio de metas duplicadas).

   * Frontend: `npm run build -- --configuration production`

3. **Validação de Migrações:** Verificar se o modelo do `AppDbContext` está sincronizado com a pasta `Migrations/` (`dotnet ef migrations has-pending-model-changes`).

4. **Build de Imagem e Deploy:** Gerar imagens Docker da API e do Angular; publicar automaticamente em `staging` ao fazer merge na branch `develop` e promover para `production` via aprovação manual na branch `main`.

## 4. Observabilidade Mínima

### Padrão de Logs Estruturados

Adotar a biblioteca **Serilog** no ASP.NET Core configurada para emitir logs estruturados em JSON contendo campos padronizados:

* `Timestamp`, `Level` (`Information`, `Warning`, `Error`), `CorrelationId` (identificador único por requisição HTTP), `Module` (ex.: `Targets`, `Sacraments`), `Endpoint`, `StatusCode` e `ElapsedMs`.

* No ambiente `Local`, exibir os logs formatados no terminal para facilitar o aprendizado e a depuração das queries SQL geradas pelo EF Core.

### Métricas de Saúde e Alertas Críticos (Dia 1 em Produção)

* **Health Check Endpoint:** Configurar `app.MapHealthChecks("/health")` verificando a saúde da API e a conexão ativa com o PostgreSQL (`AspNetCore.HealthChecks.NpgSql`).

* **Alertas Essenciais:**

  1. **Indisponibilidade do Banco:** Disparar alerta imediato se `/health` retornar status diferente de `200 Healthy` por mais de 1 minuto.

  2. **Erro de Aplicação (`HTTP 5xx`):** Alertar quando a taxa de respostas `500` ultrapassar 1% das requisições em uma janela de 5 minutos.

  3. **Degradação de Performance:** Alertar se o tempo de resposta (P95) dos endpoints de gráficos e medidores (`/api/dashboard/gauges`, `/api/sacraments`) exceder 500 ms.

  4. **Falha de Integração (Fase 3):** Alertar caso tanto a API principal do Gemini quanto o fallback do OpenRouter falhem na mesma requisição de chat.