# Etapa 01 — Preparação do ambiente de desenvolvimento

Projeto Ala | Fase 1 — MVP local | Referência: 09/12/2026

**Status:** roteiro preparado; execução e validação na máquina do desenvolvedor pendentes.

## Objetivo

Preparar Ubuntu com .NET SDK 10 LTS instalado no diretório do usuário, Node.js 24 LTS via NVM, Angular CLI 22 sem instalação global e Docker disponível para a etapa de banco de dados. Esta etapa não cria a API, o frontend Angular nem containers.

## Decisões técnicas

- .NET 10 LTS substitui .NET 8/9 da especificação original; Angular 22 e Node 24 (>= 24.15.0) são a base proposta.
- SDK em `$HOME/.dotnet/10`; PATH e DOTNET_ROOT alterados apenas no shell ativado. Não usar `sudo` para instalar SDK ou `npm install -g @angular/cli`.
- CLI Angular temporária via `npm exec`; após criar o frontend, usar a CLI de `node_modules`.
- `.nvmrc` e `global.json` versionados registram as versões escolhidas; `.cache/nuget/packages` fica fora do Git.
- O script de instalação não instala bibliotecas nativas do Ubuntu; se faltarem dependências, diagnosticar conforme a versão do Ubuntu antes de instalar algo. NVM e Docker são pré-requisitos (Docker apenas será verificado aqui).

## 1. Verificar pré-requisitos

```bash
cat /etc/os-release
uname -m
command -v curl
command -v git
command -v nvm
nvm ls
```

Se o NVM estiver instalado mas não carregado no Bash, execute:

```bash
export NVM_DIR="$HOME/.nvm"
[ -s "$NVM_DIR/nvm.sh" ] && . "$NVM_DIR/nvm.sh"
nvm --version
```

## 2. Criar o repositório

Execute a partir do diretório em que deseja guardar o projeto (pasta nova):

```bash
mkdir ProjetoAla
cd ProjetoAla
git init -b main
mkdir -p docs/etapas backend frontend scripts
```

Crie `.gitignore` na raiz e adicione as entradas abaixo (se já existir, preserve o conteúdo anterior):

```gitignore
.cache/
node_modules/
**/bin/
**/obj/
**/.angular/
**/dist/
.env
.env.*
!.env.example
```

## 3. Node.js via NVM

Na raiz:

```bash
nvm install 24
nvm use 24
node --version
npm --version
node --version > .nvmrc
nvm use
```

Confirme Node 24.15.0 ou superior dentro da série 24. `.nvmrc` registra a versão exata instalada. Não alteramos o alias default do NVM explicitamente; em uma instalação que ainda não possui alias default, o próprio NVM pode criá-lo ao instalar uma versão.

## 4. Instalar .NET SDK 10 no diretório do usuário

```bash
mkdir -p "$HOME/.dotnet/10"
curl -fsSL https://dot.net/v1/dotnet-install.sh -o /tmp/dotnet-install-projeto-ala.sh
bash /tmp/dotnet-install-projeto-ala.sh --channel 10.0 --quality GA --install-dir "$HOME/.dotnet/10" --no-path
export DOTNET_ROOT="$HOME/.dotnet/10"
export PATH="$DOTNET_ROOT:$PATH"
dotnet --version
dotnet --list-sdks
dotnet --info
```

Não há instalação via apt nem alteração permanente em `.bashrc`. O SDK fornece compilador, CLI e runtimes. O script deve ser baixado da origem oficial. Se desejar, inspecione-o antes de executar com `less /tmp/dotnet-install-projeto-ala.sh`.

Na raiz do repositório, registre a versão:

```bash
dotnet new globaljson --sdk-version "$(dotnet --version)" --roll-forward latestPatch
cat global.json
```

`latestPatch` permite correções no mesmo feature band do SDK e não permite saltar automaticamente para outro major/minor. `global.json` seleciona um SDK instalado; não o instala nem configura PATH.

## 5. Ativação por terminal

Crie `scripts/activate.sh` (Bash) com as seguintes responsabilidades: detectar a raiz usando `BASH_SOURCE`; carregar o NVM se necessário; selecionar a versão de `.nvmrc`; exportar `DOTNET_ROOT`, `PATH` e `NUGET_PACKAGES` para `$PROJECT_ROOT/.cache/nuget/packages`. O conteúdo completo do script está na orientação da etapa.

Da raiz, em cada novo terminal:

```bash
source scripts/activate.sh
node --version
dotnet --version
printf '%s\n' "$NUGET_PACKAGES"
```

Não use `bash scripts/activate.sh`: um subprocesso não mantém as variáveis no shell pai. Caso use outro shell (por exemplo fish), abra Bash antes de executar o roteiro.

## 6. Angular CLI sem instalação global

```bash
npm exec --yes --package=@angular/cli@22 -- ng version
```

A CLI pode ser baixada para o cache de usuário do npm. Nenhum workspace é criado e não há instalação global. Na etapa do frontend, a versão de CLI será gravada no `package.json` e no `package-lock.json`.

## 7. Verificar Docker

```bash
docker --version
docker compose version
docker info --format '{{.ServerVersion}}'
```

Se faltar Docker ou permissão para acessar o daemon, registrar o erro; não alterar grupos ou permissões automaticamente. Não criar container nesta etapa.

## 8. Validação e commit

```bash
command -v node
command -v dotnet
node --version
npm --version
dotnet --version
dotnet --list-sdks
cat .nvmrc
cat global.json
npm exec --yes --package=@angular/cli@22 -- ng version
docker compose version
git status --short
```

Critérios de aceite (marcar somente após executar):

- [ ] Node 24 compatível instalado via NVM e `.nvmrc` criado.
- [ ] SDK .NET 10 funcionando a partir do diretório do usuário.
- [ ] `global.json` criado e selecionando o SDK correto.
- [ ] CLI Angular 22 executada sem instalação global.
- [ ] `source scripts/activate.sh` funciona em novo terminal Bash.
- [ ] Docker Engine e Compose disponíveis.
- [ ] Documentação salva em `docs/etapas/01-preparacao-ambiente.md`.

Após baixar este arquivo e colocá-lo no caminho acima, execute:

```bash
git add .gitignore .nvmrc global.json scripts/activate.sh docs/etapas/01-preparacao-ambiente.md
git commit -m "chore: configure local development environment"
```

Se o Git solicitar identificação, configure `user.name` e `user.email` localmente no repositório (sem `--global`). Git não versiona diretórios vazios; backend e frontend serão rastreados quando tiverem arquivos.

## Referências oficiais

- https://dotnet.microsoft.com/en-us/platform/support/policy
- https://learn.microsoft.com/pt-br/dotnet/core/tools/dotnet-install-script
- https://learn.microsoft.com/pt-br/dotnet/core/install/linux-scripted-manual
- https://learn.microsoft.com/pt-br/dotnet/core/tools/global-json
- https://angular.dev/reference/versions
- https://angular.dev/tools/cli/setup-local

## Próxima etapa

Criar a solução .NET, o projeto ASP.NET Core Web API com controllers, estudar os arquivos gerados, compilar e executar a primeira API. Banco de dados e frontend serão tratados em etapas próprias.
