# Etapa 02 — Criação do backend ASP.NET Core

**Projeto:** Panel Ward  
**Status:** roteiro de implementação; execução local pendente de validação.  
**Pré-requisito:** Etapa 01 — ambiente de desenvolvimento configurado.

## 1. Objetivo

Criar a solução .NET 10 e o projeto ASP.NET Core Web API com Controllers, organizar a estrutura modular, introduzir injeção de dependência e disponibilizar um endpoint técnico com OpenAPI e Scalar. Não há banco de dados, autenticação ou frontend nesta etapa.

## 2. Ativar o ambiente

A partir do repositório local:

```bash
cd ~/Documents/panel-ward
source scripts/activate.sh
dotnet --version
node --version
dotnet --list-sdks
dotnet --help
dotnet new list
```

O SDK permanece instalado no diretório do usuário. Não são instaladas ferramentas globais adicionais.

## 3. Criar solução e projeto

A partir da raiz:

```bash
cd backend
dotnet new sln --name PanelWard
ls -la
cat PanelWard.slnx

dotnet new webapi \
  --name PanelWard.Api \
  --output PanelWard.Api \
  --framework net10.0 \
  --use-controllers \
  --no-https

dotnet sln PanelWard.slnx add PanelWard.Api/PanelWard.Api.csproj
dotnet sln PanelWard.slnx list
cat PanelWard.slnx
cd PanelWard.Api
cat PanelWard.Api.csproj
```

- `.slnx`: agrupa projetos, no formato XML padrão do .NET 10.
- `.csproj`: define uma unidade de compilação, framework e dependências.
- `--use-controllers`: utiliza controllers com roteamento por atributos.
- `--no-https`: exclusivamente para desenvolvimento local com dados fictícios. Não expor a API sem autenticação/HTTPS em redes externas.
- `Nullable`: habilita análise de nulabilidade; `ImplicitUsings`: importa namespaces comuns.

## 4. Restaurar, compilar e executar o template

No diretório `backend/PanelWard.Api`:

```bash
dotnet restore
dotnet build --no-restore
ASPNETCORE_ENVIRONMENT=Development dotnet run --no-launch-profile --urls http://localhost:5000
```

Em outro terminal, teste (se o template contém o endpoint de exemplo):

```bash
curl -i http://localhost:5000/weatherforecast
curl -i http://localhost:5000/openapi/v1.json
```

Encerre o servidor com `Ctrl+C`. Se a porta estiver ocupada, utilize outra porta de loopback e ajuste os testes.

## 5. Estrutura modular inicial

No diretório `backend/PanelWard.Api`, remova apenas os arquivos de demonstração gerados pelo template:

```bash
rm -f Controllers/WeatherForecastController.cs WeatherForecast.cs
rmdir Controllers 2>/dev/null || true
mkdir -p Modules Shared
mkdir -p Modules/SystemStatus/{Controllers,Services,Schemas}
```

Crie manualmente os arquivos abaixo com o código apresentado na orientação da etapa:

- `Modules/SystemStatus/Schemas/SystemStatusResponse.cs`: record de resposta com nome e status da aplicação.
- `Modules/SystemStatus/Services/ISystemStatusService.cs`: contrato do serviço.
- `Modules/SystemStatus/Services/SystemStatusService.cs`: implementação que retorna o DTO.
- `Modules/SystemStatus/Controllers/SystemStatusController.cs`: controller GET `/api/system/status`, com injeção via construtor.
- `Program.cs`: registra controllers, OpenAPI e serviço scoped; configura Scalar somente em Development e mapeia controllers.
- `PanelWard.Api.http`: substitui a requisição de exemplo pela requisição GET do endpoint técnico (opcional).

Não criar entidades ou repositories artificiais para o endpoint técnico: ele não consulta um banco. `SystemStatus` é um módulo técnico/didático, não um indicador eclesiástico. O endpoint não substitui o health check do banco de dados planejado para a infraestrutura.

## 6. Instalar Scalar localmente como dependência

```bash
dotnet add package Scalar.AspNetCore
dotnet list package
```

O pacote é registrado no `.csproj` com a versão resolvida pelo NuGet. Não é uma instalação global de ferramenta CLI. O gerador OpenAPI vem do template.

## 7. Validar a API

```bash
dotnet build
ASPNETCORE_ENVIRONMENT=Development dotnet run --no-launch-profile --urls http://localhost:5000
```

Em outro terminal:

```bash
curl -i http://localhost:5000/api/system/status
curl -i http://localhost:5000/openapi/v1.json
```

Acesse `http://localhost:5000/scalar/v1` no navegador, selecione o endpoint GET `/api/system/status` e execute a requisição. Espera-se HTTP 200 com JSON contendo `application` e `status` (`Panel Ward`, `running`). Uma resposta 404 na raiz `/` é normal, pois nenhuma rota foi mapeada ali.

Para desenvolvimento com hot reload, encerre o servidor anterior e execute:

```bash
ASPNETCORE_ENVIRONMENT=Development dotnet watch run --no-launch-profile --urls http://localhost:5000
```

Encerre com `Ctrl+C`.

## 8. Revisão dos comandos e conceitos

| Comando | Finalidade |
|---|---|
| `dotnet new` | Gerar artefatos a partir de templates. |
| `dotnet sln ... add` | Associar projeto à solução. |
| `dotnet restore` | Resolver e restaurar dependências NuGet. |
| `dotnet build` | Compilar o código (restaura dependências por padrão). |
| `dotnet run` | Compilar e executar a aplicação. |
| `dotnet watch run` | Executar monitorando alterações de código. |
| `dotnet add package` | Adicionar uma dependência NuGet ao projeto. |
| `dotnet list package` | Listar dependências do projeto. |

Fluxo HTTP: cliente → Kestrel → pipeline/roteamento → Controller → interface do Service (resolvida pela DI) → DTO → serialização JSON → resposta HTTP.

`AddControllers` registra serviços MVC; `MapControllers` mapeia rotas por atributos. `AddScoped` fornece uma instância por escopo da requisição; `AddTransient` cria uma instância a cada resolução; `AddSingleton` compartilha uma instância durante a vida da aplicação. O uso de uma interface separa consumidor da implementação, mas não exige uma interface para toda classe.

## 9. Critérios de aceite

- [ ] SDK .NET 10 selecionado via ambiente local.
- [ ] Solução `PanelWard.slnx` contém `PanelWard.Api`.
- [ ] `dotnet build` termina sem erros.
- [ ] Controller e service de exemplo substituídos pela estrutura modular.
- [ ] GET `/api/system/status` retorna 200 e JSON esperado.
- [ ] OpenAPI disponível em `/openapi/v1.json` em Development.
- [ ] Scalar disponível em `/scalar/v1` em Development.
- [ ] Nenhuma instalação global adicional ou dados reais expostos.
- [ ] Documentação salva e commit criado.

Os testes acima são manuais; testes automatizados e verificação do banco serão introduzidos em etapas posteriores. A execução na máquina do desenvolvedor ainda precisa ser confirmada.

## 10. Versionamento

Salve este arquivo em `docs/etapas/02-criacao-backend-aspnet-core.md`. Na raiz do repositório:

```bash
cd ~/Documents/panel-ward
git status
git add backend/ docs/etapas/02-criacao-backend-aspnet-core.md
git diff --cached --stat
git commit -m "feat(api): initialize ASP.NET Core modular backend"
```

Diretórios vazios não são versionados pelo Git. Não incluir `bin/`, `obj/`, `.cache/` ou segredos.

## 11. Decisões e próximos passos

- Nome técnico `PanelWard`, alinhado ao diretório `panel-ward`; documentação original utiliza `ProjetoAla`.
- Monólito modular em um projeto de aplicação, com projeto de testes futuro.
- Scalar como interface OpenAPI; documentação interativa apenas em Development.
- HTTP restrito ao localhost; usar somente dados fictícios sem autenticação.
- Próxima etapa: PostgreSQL 16 + pgvector via Docker Compose, portas, volumes, redes e variáveis de ambiente.

## Referências

- Templates .NET: https://learn.microsoft.com/en-us/dotnet/core/tools/dotnet-new-sdk-templates
- Controllers: https://learn.microsoft.com/en-us/aspnet/core/web-api/?view=aspnetcore-10.0
- OpenAPI/Scalar: https://learn.microsoft.com/en-us/aspnet/core/fundamentals/openapi/using-openapi-documents?view=aspnetcore-10.0
