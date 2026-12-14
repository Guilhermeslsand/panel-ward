# Etapa 00 — Diagnóstico do ambiente

- Status: diagnóstico principal informado; verificações complementares pendentes.
- Data: 2026-12-12
- Backlog: T-01
- Commit: não confirmado.

## 1. Objetivo
Reaproveitar o ambiente existente de `panel-ward` sem reinstalar ferramentas nem modificar dados persistidos.

## 2. Evidências e decisões

| Item | Estado |
|---|---|
| Java | 21, confirmado pelo desenvolvedor |
| Node.js | v24.24.0, saída fornecida |
| npm | 11.21.3, saída fornecida |
| NVM | Instalado, informado |
| PostgreSQL | Imagem pgvector/pgvector:pg16 no Compose |
| vector | Ativo, informado pelo desenvolvedor |
| Porta | 5433 por padrão; efetiva ainda não verificada |
| Schema e scripts init | Conteúdo não inspecionado |

Preservar Docker Compose e volume `postgres_data`. O bind `127.0.0.1` restringe a publicação da porta do banco ao host local. O cliente Java no host usa `jdbc:postgresql://127.0.0.1:5433/<banco>` se a porta padrão estiver ativa; no Compose usa `db:5432`.

## 3. Comandos e resultados

Executados pelo desenvolvedor (saídas fornecidas):

```bash
node --version # v24.24.0
npm --version  # 11.21.3
```

Complementares, ainda não executados/confirmados nesta conversa; não impedem a inicialização do Spring Web, mas os do banco precisam ser resolvidos antes do Flyway:

```bash
java -version
javac -version
printf '%s\n' "$JAVA_HOME"
nvm --version
docker compose ps
docker compose port db 5432
ls -la infra/postgres/init
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "\dt"'
```

Não publicar `.env` nem senhas. Scripts de `/docker-entrypoint-initdb.d` executam na inicialização de um diretório de dados vazio, não a cada restart. Não remover volumes, não executar clean nem criar baseline automático para mascarar divergências.

## 4. Conceitos Java
- JDK: ferramentas de desenvolvimento (`javac`, `javap`) e runtime. Java 21 é a baseline.
- JVM: carrega, verifica e executa bytecode; pode interpretar e compilar código quente via JIT. JRE é o ambiente de execução, não necessariamente uma distribuição separada moderna.
- `JAVA_HOME`: aponta para o diretório do JDK; `PATH` determina o executável localizado pelo shell. Podem apontar para versões diferentes. `./mvnw --version` identifica o runtime realmente usado pelo Maven.
- Classpath: locais onde classes e recursos são procurados. O Maven resolve dependências e organiza os classpaths de compilação, testes e execução.

## 5. Checklist
- [x] Java 21 informado.
- [x] Node e npm confirmados por saída.
- [x] pgvector ativo informado.
- [ ] JDK efetivo do Maven confirmado.
- [ ] Health, porta efetiva e schema verificados antes da etapa 02.
- [ ] Scripts de inicialização inspecionados antes do Flyway.

Nenhuma alteração no repositório ou banco foi executada pelo assistente. Próxima etapa: Spring Boot e Maven.
