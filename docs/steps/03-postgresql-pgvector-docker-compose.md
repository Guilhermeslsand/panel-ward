# Etapa 03 — PostgreSQL, pgvector e Docker Compose

Projeto: Panel Ward | Ambiente: Pop!_OS | Pré-requisito: etapas 01 e 02 validadas.

## Objetivo

Executar PostgreSQL 16 com pgvector em Docker, com persistência, acesso restrito ao host local, health check e credenciais fora do Git. A API permanece no host; a integração Npgsql/EF Core e as migrations serão feitas na etapa 04. Utilize apenas dados fictícios nesta fase.

## 1. Verificar pré-requisitos

Na raiz do repositório:

```bash
cd ~/Documents/panel-ward
docker --version
docker compose version
docker info --format '{{.ServerVersion}}'
docker ps
ss -ltn | grep -E ':(5432|5433)[[:space:]]' || true
```

## 2. Preparar arquivos

```bash
mkdir -p infra/postgres/init
```

- Criar `docker-compose.yml` na raiz, com serviço `db`, imagem `pgvector/pgvector:pg16`, volume `postgres_data` em `/var/lib/postgresql/data`, bind mount somente leitura de `infra/postgres/init` para `/docker-entrypoint-initdb.d`, porta `127.0.0.1:${POSTGRES_PORT:-5433}:5432`, health check `pg_isready` e política `restart: unless-stopped`.
- Criar `.env.example` com `POSTGRES_DB=panel_ward`, `POSTGRES_USER=panel_ward`, `POSTGRES_PASSWORD=change_me_local`, `POSTGRES_PORT=5433`.
- Criar `infra/postgres/init/01-enable-vector.sql`, contendo a habilitação idempotente da extensão `vector` (`CREATE EXTENSION IF NOT EXISTS vector;`).
- Conferir `.gitignore`: `.env` e `.env.*` ignorados, `!.env.example` permitido.
- A imagem fornece os binários da extensão; o SQL habilita a extensão no banco. Os scripts de inicialização só são executados em um diretório de dados vazio. A migration da etapa 04 deverá habilitar a extensão de forma idempotente também, para suportar bancos provisionados por outros meios.

```bash
cp -n .env.example .env
chmod 600 .env
openssl rand -hex 24
nano .env
git check-ignore .env
```

Substituir a senha de exemplo por um valor aleatório gerado localmente. Não divulgar a senha em mensagens ou commits. A porta 5433 no host evita conflito com 5432; se necessário, modificar POSTGRES_PORT antes de subir o serviço.

## 3. Validar e iniciar

```bash
docker compose config --quiet
docker compose pull db
docker compose up -d db
docker compose ps
docker compose logs --tail=60 db
docker compose port db 5432
docker compose exec db pg_isready -h 127.0.0.1
```

Esperar o estado healthy. Se não estiver saudável, consultar logs; não apagar volumes para corrigir automaticamente.

## 4. Acessar o banco sem instalar psql no host

```bash
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Dentro do psql: `\conninfo`, `\l`, `\dn`, `\dt`, `\dx`, `\q`.

Consultas de verificação:

```sql
SELECT current_database(), current_user;
SHOW server_version;
SELECT extname, extversion FROM pg_extension WHERE extname = 'vector';
SELECT '[1,2,3]'::vector <-> '[1,2,4]'::vector AS distance;
```

A distância euclidiana esperada é 1. Para o exercício de SQL/JSONB/vetores apresentado na conversa, usar tabela temporária dentro de transação e finalizar com ROLLBACK. Não criar tabelas de negócio manualmente.

Caso a extensão esteja ausente em um volume já inicializado, verificar a instalação e executar `CREATE EXTENSION IF NOT EXISTS vector;` no banco correto com usuário autorizado.

## 5. Validar autenticação e porta publicada

```bash
docker compose exec db sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT 1;"'
docker compose port db 5432
```

O primeiro teste força conexão TCP dentro do container. O resultado do segundo deve ser `127.0.0.1:5433` (ou a porta configurada). Se `psql` já estiver disponível no host, testar também `psql -h 127.0.0.1 -p 5433 -U panel_ward -d panel_ward -W -c 'SELECT 1;'`. Caso contrário, o teste da API via host será concluído na etapa 04. Não é necessário instalar outro cliente.

Parâmetros da conexão futura: host 127.0.0.1, porta 5433 (ou a configurada), database panel_ward, user panel_ward e senha do `.env`. O usuário inicial é superusuário de desenvolvimento; um papel de privilégios mínimos será necessário antes de uso real.

## 6. Ciclo de vida e persistência

```bash
docker compose stop db
docker compose start db
docker compose down
docker compose up -d db
docker compose ps
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT extname FROM pg_extension WHERE extname = '\''vector'\'';"'
docker volume ls
```

`down` remove containers e rede do Compose, não o volume nomeado por padrão. `down -v` apaga volumes associados ao projeto e é destrutivo: não executar nesta etapa. Alterar POSTGRES_PASSWORD no `.env` não muda a senha de um banco já inicializado; é necessário alterar a senha no PostgreSQL de modo coordenado. O pg_isready verifica disponibilidade, não a validade das credenciais ou a presença da extensão.

## 7. Backup local opcional

```bash
mkdir -p .cache/backups
docker compose exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > .cache/backups/panel_ward.dump
test -s .cache/backups/panel_ward.dump
docker compose exec -T db pg_restore --list < .cache/backups/panel_ward.dump
```

Manter backups fora do Git. A listagem confirma que o arquivo é legível, mas não substitui um teste de restauração. O backup lógico não inclui todos os objetos globais, como roles.

## 8. Critérios de aceite

- [ ] Docker e Compose disponíveis.
- [ ] Configuração Compose válida e `.env` ignorado pelo Git.
- [ ] Container saudável, com porta publicada apenas em loopback.
- [ ] PostgreSQL 16 e banco `panel_ward` confirmados.
- [ ] Extensão vector habilitada e teste vetorial correto.
- [ ] Conexão TCP autenticada dentro do container bem-sucedida.
- [ ] Extensão preservada após recriação do container.
- [ ] Nenhuma tabela de negócio criada manualmente.
- [ ] Documentação salva e commit realizado.

## 9. Versionamento

Salvar este arquivo em `docs/etapas/03-postgresql-pgvector-docker-compose.md`.

```bash
git status --short
git add docker-compose.yml .env.example .gitignore infra/postgres/init/01-enable-vector.sql docs/etapas/03-postgresql-pgvector-docker-compose.md
git diff --cached --stat
git commit -m "chore(infra): configure PostgreSQL and pgvector with Docker Compose"
```

Não incluir `.env` nem backups.

## Decisões e limitações

- Porta 5433 no host e 5432 no container, para evitar colisões.
- Tag `pg16` é móvel dentro da série PostgreSQL 16; fixar versão/digest e planejar atualizações antes do deploy.
- A extensão é habilitada no bootstrap local; migrations futuras também tratarão sua criação idempotente.
- Sem autenticação na API nesta fase: dados fictícios, acesso local apenas.
- Não foram executados comandos no computador do desenvolvedor; validação local pendente.

## Próxima etapa

EF Core 10, Npgsql, ferramentas locais dotnet-ef, User Secrets, AppDbContext, mapeamento e migrations, configuração de dependências e health check integrado ao banco. As tabelas de negócio serão introduzidas nas respectivas fatias verticais.

## Referências oficiais

- https://github.com/pgvector/pgvector
- https://hub.docker.com/_/postgres
- https://docs.docker.com/guides/postgresql/immediate-setup-and-data-persistence/
- https://docs.docker.com/guides/postgresql/networking-and-connectivity/
