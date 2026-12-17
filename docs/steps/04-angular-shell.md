# Etapa 04 — Inicialização do Angular, layout e integração HTTP

**Projeto:** Panel Ward  
**Status:** roteiro de implementação; execução e testes locais pendentes. Etapas 00–03 validadas pelo desenvolvedor.  
**Data de referência:** 15/12/2026.

## 1. Objetivos

Construir a fundação do frontend SPA: workspace Angular, componentes standalone, rotas, layout responsivo, tema Aura, gráficos ECharts, comunicação com o Spring Boot, tratamento ProblemDetail e testes Vitest. O dashboard de demonstração não representa dados reais da ala. Os CRUDs começam na etapa 05.

## 2. Pré-requisitos e decisões

- Node 24.24.0 e npm 11.21.3 informados pelo desenvolvedor; NVM disponível.
- Java 21, Spring Boot 4.1.3, PostgreSQL 16/pgvector e Flyway já validados. Nenhuma alteração em banco, Compose, migrations ou dependências Maven nesta etapa.
- Angular 21 LTS, TypeScript e RxJS resolvidos pelo CLI, PrimeNG 21.0.4, PrimeUI Themes 2.0.3, PrimeIcons 7, Angular CDK 21, ngx-echarts 21.0.0 e ECharts 6.
- A escolha de PrimeNG 21.0.4 evita o novo licenciamento por chave da linha 22, mas limita a manutenção futura. Rever dependências, licenças e vulnerabilidades antes da publicação; não confundir ausência de alerta com segurança garantida. Versões exatas resolvidas devem ser registradas no lockfile.
- SCSS, tema claro Aura, layout próprio com componentes PrimeNG, sem Tailwind, SSR ou autenticação. Visualização de diagnóstico com dados sintéticos.
- Proxy de desenvolvimento e URLs relativas `/api`: evita espalhar hosts no código e prepara um proxy reverso de produção. O CORS existente permanece válido, embora o proxy local dispense CORS no navegador. O proxy do CLI não integra o build de produção.

## 3. Inicialização do workspace

Executar na raiz do repositório, garantindo que o diretório frontend não contém trabalho a preservar:

```bash
cd ~/Documents/panel-ward
nvm use 24.24.0
node --version
npm --version
npx --yes @angular/cli@21 new panel-ward-web --directory=frontend --routing --style=scss --standalone --ssr=false --skip-git --package-manager=npm --test-runner=vitest --file-name-style-guide=2025 --defaults
cd frontend
printf '24.24.0\n' > .nvmrc
npx ng version
```

Verificar a licença, disponibilidade e peer dependencies no registro npm antes de instalar:

```bash
npm view primeng@21.0.4 version license peerDependencies
npm view @primeuix/themes@2.0.3 version license
npm view ngx-echarts@21.0.0 version peerDependencies
npm install --save-exact primeng@21.0.4 @primeuix/themes@2.0.3 primeicons@7 @angular/cdk@21 ngx-echarts@21.0.0 echarts@6
npm ls --depth=0
npm audit
```

Caso surja ERESOLVE, verificar as faixas de versões conflitantes. Não usar --force ou --legacy-peer-deps como solução automática. A consulta do npm na máquina é a verificação final dos metadados exatos; não foi possível executar a instalação aqui.

## 4. Estrutura e responsabilidades

```text
frontend/
├── .nvmrc
├── angular.json
├── package.json
├── package-lock.json
├── proxy.conf.json
└── src/
    ├── index.html
    ├── styles.scss
    └── app/
        ├── app.ts
        ├── app.html
        ├── app.scss
        ├── app.spec.ts
        ├── app.config.ts
        ├── app.routes.ts
        ├── core/
        │   ├── http/api-error.ts
        │   ├── http/api-error.interceptor.ts
        │   └── services/status-api.ts
        │       # teste adjacente: status-api.spec.ts
        ├── shared/
        │   └── ui/coming-soon.ts
        └── features/
            └── dashboard/dashboard.ts
```

O App funciona como shell, com navegação e outlet. Core concentra serviços de infraestrutura e políticas transversais. Shared contém elementos visuais reutilizáveis. Features encapsula páginas e regras de apresentação por domínio. Evitar transformar shared em depósito de lógica específica. As rotas dos módulos previstos usam uma tela de estado vazio até que as fatias verticais sejam implementadas.

```bash
mkdir -p src/app/core/{http,services} src/app/shared/ui src/app/features/dashboard
```

## 5. Proxy e configuração

Arquivo `frontend/proxy.conf.json`:

```json
{
  "/api/**": {
    "target": "http://127.0.0.1:8080",
    "secure": false
  }
}
```

Adicionar `proxyConfig` ao objeto `projects.panel-ward-web.architect.serve.options` de angular.json, preservando as demais propriedades. O fragmento de configuração é:

```json
{
  "proxyConfig": "proxy.conf.json"
}
```

A opção secure false é dispensável para o destino HTTP local e não deve ser usada para desativar verificação TLS em produção. No HTML inicial definir o idioma pt-BR e o título Panel Ward. O tema Aura é registrado em app.config.ts e o CSS de PrimeIcons é importado globalmente. A política de aparência clara evita inconsistências entre componentes e gráficos nesta fase. Nenhum segredo deve ser inserido em arquivos frontend: todo JavaScript distribuído ao navegador é inspecionável.

## 6. Conceitos de Angular e TypeScript

### Standalone, bootstrap e DI

Componentes standalone declaram as dependências de template localmente e não exigem NgModule próprio. O bootstrap carrega a aplicação e o injector de ambiente. Providers globais configuram Router, HttpClient e PrimeNG. Serviços fornecidos na raiz têm normalmente uma instância por injector de raiz, assim como beans singleton do Spring são compartilhados por contexto, mas os ciclos de vida não são equivalentes. A DI do Angular utiliza tokens; interfaces TypeScript desaparecem na compilação e não servem como tokens em runtime.

### TypeScript e Java

Java possui tipagem nominal de classes e interfaces; TypeScript usa principalmente compatibilidade estrutural. Uma interface TypeScript para um DTO não valida automaticamente o JSON retornado pelo servidor. O parâmetro genérico do HttpClient descreve o tipo esperado pelo compilador, não é um parser de schema. Contratos OpenAPI e validação runtime podem complementar a segurança. Unknown exige estreitamento de tipos antes de acessar propriedades; preferir a any em fronteiras de confiança.

### Router e lazy loading

RouterOutlet recebe a página ativa. RouterLink e RouterLinkActive fazem navegação SPA e estado ativo. Rotas carregam componentes sob demanda por importação dinâmica, permitindo divisão do bundle. O redirecionamento inicial usa correspondência completa e a rota coringa encaminha caminhos desconhecidos à visão geral. Em produção o servidor deve devolver index.html para rotas SPA, preservando os caminhos da API e dos arquivos estáticos.

### Signals, computed e OnPush

Signals guardam valores observáveis pelo mecanismo de reatividade do Angular. Computed deriva valores e rastreia dependências automaticamente, sem duplicar estado. Signals mutáveis devem ser atualizados explicitamente e objetos/arrays não devem ser modificados silenciosamente em profundidade. OnPush reduz verificações desnecessárias e coopera com a leitura de signals no template. Angular 21 utiliza detecção zoneless por padrão em projetos novos; não é necessário adicionar Zone.js apenas por hábito.

### RxJS e ciclo de vida

HttpClient retorna Observables, normalmente frios: cada assinatura pode iniciar uma nova requisição. A requisição de diagnóstico é executada ao entrar na página ou atualizar. O estado de carregamento impede cliques simultâneos; finalize encerra o indicador, inclusive em erro e cancelamento. takeUntilDestroyed com DestroyRef encerra a assinatura quando a página é destruída. Signals servem ao estado de apresentação; RxJS à composição de fluxos e I/O. Não é necessário NgRx nesta fase.

### Interceptor e ProblemDetail

O interceptor funcional processa erros HTTP antes da página. Normaliza status, mensagem, requestId e erros por campo quando disponíveis, preservando o erro como falha do Observable. Status 0 pode indicar rede, CORS ou conexão interrompida. Não exibir mensagens internas de 5xx; não repetir automaticamente requisições de escrita. O requestId recebido em cabeçalho ou corpo permite correlacionar a ocorrência com o log do Spring. A tela apresenta a falha e permite tentar novamente sem recarregar a SPA.

### PrimeNG e ECharts

O tema centralizado permite padronizar aparência. O shell usa layout próprio responsivo. PrimeNG fornece botões e cards. ECharts usa registros seletivos de gráfico Gauge e CanvasRenderer com ngx-echarts, evitando importar o catálogo inteiro. O gráfico deve ter altura explícita para renderizar; nesta etapa representa 75% fictícios, não um KPI. O texto adjacente oferece alternativa ao gráfico visual.

## 7. Fluxo de comunicação

```mermaid
flowchart LR
  A[Dashboard Angular] --> B[Status API service]
  B --> C[HttpClient e interceptor]
  C --> D[Proxy do Angular CLI]
  D --> E[Spring MVC GET /api/status]
  E --> D --> C --> B --> A
```

A resposta esperada contém application igual a panel-ward-api e status UP. Esse endpoint confirma comunicação com a aplicação, mas não é uma verificação independente da saúde do banco. O Actuator é o endpoint de saúde da infraestrutura.

## 8. Testes e execução

Em um terminal, com o banco existente ativo:

```bash
cd ~/Documents/panel-ward
docker compose up -d db
cd backend
set -a
source ../.env
set +a
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

Usar source apenas com arquivo confiável e compatível com Bash.

Em outro terminal:

```bash
cd ~/Documents/panel-ward/frontend
nvm use
npm start -- --host 127.0.0.1 --port 4200
```

Acessar http://127.0.0.1:4200 e verificar o shell, rotas, gráfico e estado da API. Confirmar o proxy:

```bash
curl -i http://127.0.0.1:8080/api/status
curl -i http://127.0.0.1:4200/api/status
curl -i http://127.0.0.1:8080/actuator/health
```

Testes de HTTP com TestBed e HttpTestingController substituem a rede real por um backend de teste. O provider HttpClient deve preceder o provider de testes. Validar sucesso, ProblemDetail 409 e status 0; verificar ausência de requisições pendentes. Teste do shell utiliza Router sem iniciar o servidor. O Vitest não necessita do Docker para esses testes.

```bash
npm test -- --watch=false
npm run build
```

Validar manualmente: desligar apenas o backend, atualizar o diagnóstico e conferir a mensagem; religar o backend e tentar novamente. Conferir a interface em largura pequena e a navegação por teclado. O backend não deve ser exposto na rede, nem utilizar dados reais sem autenticação.

## 9. Diagnóstico de problemas

| Sintoma | Investigação |
|---|---|
| ERESOLVE | Metadados peerDependencies; majors de Angular e integrações. |
| Gráfico vazio | Altura do contêiner e registro de GaugeChart e renderer. |
| HTTP 404 na porta 4200 | Configuração e padrão /api/** do proxy; reiniciar ng serve. |
| HTTP 0/502/504 | Backend fora do ar, porta incorreta ou erro de rede/proxy. |
| Tema não aplicado | Provider PrimeNG, preset Aura e importação global de ícones. |
| Teste de App falha | Remover expectativa de texto do scaffold antigo, substituir pelo teste do shell. |
| Build excede orçamento | Investigar bundle e imports antes de aumentar limites. |

## 10. Exercícios de revisão

1. Por que os tipos TypeScript não validam o JSON em runtime?
2. Qual a diferença entre signal, computed e Observable?
3. O que acontece se duas assinaturas forem feitas no mesmo Observable HTTP?
4. Por que a ordem dos providers nos testes HTTP é relevante?
5. Qual é a diferença entre CORS, proxy de desenvolvimento e autenticação?
6. Como lazy loading afeta o bundle inicial?
7. Por que usar URL relativa ajuda no deploy?
8. Qual a diferença entre status da API e saúde do DataSource?

## 11. Critérios de aceite e registro

- [ ] Dependências resolvidas sem forçar peer dependencies.
- [ ] Layout responsivo, navegação e rotas funcionando.
- [ ] PrimeNG e gauge ECharts renderizados.
- [ ] Diagnóstico obtém dados do backend real via proxy.
- [ ] Falhas HTTP tratadas; requestId preservado quando presente.
- [ ] Testes Vitest sem falhas; build de produção concluído.
- [ ] Documentação salva e lockfile versionado.

Resultados reais: pendentes. Os comandos acima são propostos, não executados na máquina do desenvolvedor por este assistente. A documentação não reproduz código-fonte Java, TypeScript, HTML ou SCSS; as implementações são apresentadas na conversa e mantidas no repositório.

## 12. Versionamento e próxima etapa

```bash
cd ~/Documents/panel-ward
git status --short
git diff --check
git add frontend docs/implementacao/04-angular-shell.md
git diff --cached --stat
git commit -m "feat: bootstrap Angular frontend and shared HTTP client"
```

Conferir se node_modules, dist e .angular estão ignorados. Não adicionar .env com credenciais. A próxima etapa é Metas Anuais: migration V2, entidade e repository JPA, transações, validação de duplicidade, contratos REST, formulário e tabela Angular.

## 13. Referências

- Angular: https://angular.dev/reference/versions
- Angular CLI v21: https://v21.angular.dev/cli/new
- Proxy: https://v21.angular.dev/tools/cli/serve
- HTTP: https://v21.angular.dev/guide/http/setup
- Interceptors: https://v21.angular.dev/guide/http/interceptors
- Testes HTTP: https://v21.angular.dev/guide/http/testing
- PrimeNG v21: https://primeng.dev/migration/v21
- Licenciamento PrimeUI: https://primeui.dev/nextchapter
- ngx-echarts: https://www.npmjs.com/package/ngx-echarts
