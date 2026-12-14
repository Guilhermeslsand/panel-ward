# Contratos de API e Especificação OpenAPI 3.0 — Sistema de Gestão e Indicadores da Ala (Etapa 5)

> Revisão 2 — baseline Java + Spring Boot | 12/12/2026

## 1. Padrão de Respostas, Erros e Autenticação

### Serialização e Datas

* **Formato:** JSON (`application/json`) utilizando a serialização Jackson configurada pelo Spring Boot (`camelCase` nas propriedades).

* **Datas:** Padrão ISO 8601 (`YYYY-MM-DD` para datas como `speechDate` e `meetingDate`; inteiros `year` e `month` de `1` a `12` para competências mensais).

### Padrão Único de Erros (RFC 9457 (sucessor da RFC 7807) — `ProblemDetail`)

Spring MVC oferece `ProblemDetail`. Implementar `@RestControllerAdvice` para padronizar respostas `application/problem+json` (`400`, `404`, `409`, `500`) e o campo adicional `errors`, facilitando o tratamento global via `HttpInterceptor` no Angular. Exemplo de conflito:

```json
{
  "type": "https://tools.ietf.org/html/rfc9110#section-15.5.10",
  "title": "Conflito de regra de negócio",
  "status": 409,
  "detail": "Já existe uma meta ativa cadastrada para SACRAMENT no ano de 2026.",
  "instance": "/api/targets",
  "errors": {
    "indicatorType": ["Meta duplicada para o ano informado."]
  }
}
```

### Estratégia de Autenticação (MVP Local vs. Pré-Deploy)

* **No MVP Local (Atual):** Os endpoints de negócio operam **sem exigir cabeçalho `Authorization`**, exclusivamente no perfil local isolado, com dados fictícios, permitindo testar diretamente pelo Swagger UI e pelo Angular sem fluxo de login.

* **Preparação Pré-Deploy:** Os serviços de domínio evitam dependência direta de `SecurityContextHolder`. Antes da publicação, implementar `SecurityFilterChain`, validação JWT, `@EnableMethodSecurity`, `@PreAuthorize` e filtragem por organização/perfil, conforme Etapa 6. A API deve negar acesso por padrão fora do perfil local.

---

## 2. Contratos de API por Módulo de Domínio

### A. Módulo `Dashboard` (Medidores da Página Inicial)

| Método | Rota | Descrição | Status HTTP |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/dashboard/gauges?year={year}&month={month}` | Agrega os lançamentos do mês/ano nos 6 módulos e cruza com as metas anuais cadastradas | `200`, `400` |

**Exemplo de Resposta (`200 OK`):**

```json
{
  "year": 2026,
  "month": 12,
  "gauges": [
    {
      "indicatorType": "SACRAMENT",
      "label": "Frequência Sacramental",
      "actualValue": 156.5,
      "targetValue": 200,
      "percentage": 78.25,
      "hasTarget": true,
      "hasData": true
    },
    {
      "indicatorType": "BAPTISM",
      "label": "Batismos",
      "actualValue": 2,
      "targetValue": 3,
      "percentage": 66.67,
      "hasTarget": true,
      "hasData": true
    }
  ]
}
```

### B. Módulo `Targets` (Metas Anuais)

| Método | Rota | Descrição | Status HTTP |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/targets?year={year}` | Lista todas as metas cadastradas para o ano informado | `200` |
| `POST` | `/api/targets` | Cadastra uma nova meta anual para um indicador | `201`, `400`, `409` |
| `PUT` | `/api/targets/{id}` | Atualiza o valor ou ano de uma meta existente | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/targets/{id}` | Realiza a exclusão lógica (*soft delete*) da meta | `204`, `404` |

**Payload de Entrada (`POST /api/targets`):**

```json
{
  "indicatorType": "FASTING",
  "value": 5000.00,
  "year": 2026
}
```

**Exemplo de Resposta (`201 Created`):**

```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "indicatorType": "FASTING",
  "value": 5000.00,
  "year": 2026
}
```

### C. Módulo `Speakers` (Discursantes e Convite PDF)

| Método | Rota | Descrição | Status HTTP |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/speakers?year={year}` | Lista discursantes do ano com cálculo automático de `lastSpeechDate` e `countInYear` | `200` |
| `POST` | `/api/speakers` | Cadastra um novo discursante (`name`, `speechDate`, `theme`, `position`) | `201`, `400` |
| `PUT` | `/api/speakers/{id}` | Atualiza `name`, `speechDate`, `theme` e `position` | `200`, `400`, `404` |
| `DELETE` | `/api/speakers/{id}` | Remove logicamente o registro do discursante | `204`, `404` |
| `GET` | `/api/speakers/{id}/invitation/pdf` | Renderiza o template HTML/CSS estático com os dados do discursante e retorna o arquivo `.pdf` | `200`, `404` |

**Payload de Entrada (`POST /api/speakers`):**

```json
{
  "name": "Carlos Eduardo Mendes",
  "speechDate": "2026-12-20",
  "theme": "A importância da gratidão no lar",
  "position": 1
}
```

**Exemplo de Resposta (`GET /api/speakers?year=2026` — `200 OK`):**

```json
[
  {
    "id": "8b92c110-12ab-4c3d-9e8f-112233445566",
    "name": "Carlos Eduardo Mendes",
    "speechDate": "2026-12-20",
    "theme": "A importância da gratidão no lar",
    "position": 1,
    "lastSpeechDate": "2026-04-12",
    "countInYear": 2
  }
]
```

### D. Módulo `Sacraments` (Frequência Sacramental)

| Método | Rota | Descrição | Status HTTP |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/sacraments?years={2025,2026}` | Retorna registros diários, médias mensais por ano e meta anual para os gráficos | `200` |
| `POST` | `/api/sacraments` | Registra uma nova reunião sacramental (`meetingDate` e `value`) | `201`, `400` |
| `PUT` | `/api/sacraments/{id}` | Atualiza data e quantidade de presentes (chamado pelo modal de edição) | `200`, `400`, `404` |
| `DELETE` | `/api/sacraments/{id}` | Remove logicamente o lançamento | `204`, `404` |

**Payload de Entrada (`POST /api/sacraments` e `PUT /api/sacraments/{id}`):**

```json
{
  "meetingDate": "2026-12-06",
  "value": 164
}
```

**Exemplo de Resposta (`GET /api/sacraments?years=2026` — `200 OK`):**

```json
{
  "items": [
    {
      "id": "91a2b3c4-d5e6-4789-a012-3456789abcde",
      "meetingDate": "2026-12-06",
      "value": 164,
      "month": 12,
      "year": 2026
    }
  ],
  "yearlySummaries": [
    {
      "year": 2026,
      "annualAverage": 158.4,
      "annualTarget": 200,
      "monthlyAverages": [
        { "month": 1, "average": 150.0 },
        { "month": 12, "average": 164.0 }
      ]
    }
  ]
}
```

### E. Módulo `Baptisms` (Batismos)

| Método | Rota | Descrição | Status HTTP |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/baptisms?year={year}&organization={org}` | Lista nominal dos batizados e retorna os dados consolidados (por organização, mensal, acumulado e meta mensal inteira) | `200` |
| `POST` | `/api/baptisms` | Registra um novo batismo (`personName`, `month`, `year`, `organization`) | `201`, `400` |
| `PUT` | `/api/baptisms/{id}` | Edita os dados de um batismo cadastrado | `200`, `400`, `404` |
| `DELETE` | `/api/baptisms/{id}` | Remove logicamente o registro | `204`, `404` |

**Payload de Entrada (`POST /api/baptisms`):**

```json
{
  "personName": "Mariana Oliveira",
  "month": 12,
  "year": 2026,
  "organization": "SOCIEDADE_SOCORRO"
}
```

**Exemplo de Resposta (`GET /api/baptisms?year=2026` — `200 OK`):**

```json
{
  "year": 2026,
  "annualTarget": 24,
  "totalCompleted": 19,
  "dynamicMonthlyTarget": 5,
  "byOrganization": [
    { "organization": "ELDERES", "count": 6 },
    { "organization": "SOCIEDADE_SOCORRO", "count": 5 },
    { "organization": "RAPAZES", "count": 3 },
    { "organization": "MOCAS", "count": 3 },
    { "organization": "PRIMARIA", "count": 2 }
  ],
  "monthlyProgress": [
    {
      "month": 1,
      "completed": 2,
      "accumulatedCompleted": 2,
      "monthlyTarget": 2,
      "accumulatedTarget": 2
    }
  ],
  "items": [
    {
      "id": "11223344-5566-7788-99aa-bbccddeeff00",
      "personName": "Mariana Oliveira",
      "month": 12,
      "year": 2026,
      "organization": "SOCIEDADE_SOCORRO"
    }
  ]
}
```

### F. Módulo `FollowUps` (Membros Participantes, Retornando e Recomendações)

| Método | Rota | Descrição | Status HTTP |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/follow-ups?year={year}&group={PARTICIPATING\|RETURNING\|RECOMMENDATIONS}` | Retorna os lançamentos mensais, média anual e meta anual do grupo selecionado | `200`, `400` |
| `POST` | `/api/follow-ups` | Registra um valor mensal para o tipo informado | `201`, `400`, `409` |
| `PUT` | `/api/follow-ups/{id}` | Atualiza o lançamento mensal | `200`, `400`, `404` |
| `DELETE` | `/api/follow-ups/{id}` | Remove logicamente o lançamento | `204`, `404` |

**Payload de Entrada (`POST /api/follow-ups`):**

```json
{
  "type": "RECOMMENDATION_ENDOWMENT",
  "month": 12,
  "year": 2026,
  "value": 18
}
```

**Exemplo de Resposta (`GET /api/follow-ups?year=2026&group=PARTICIPATING` — `200 OK`):**

```json
{
  "year": 2026,
  "group": "PARTICIPATING",
  "annualTarget": 200,
  "annualAverage": 172.5,
  "items": [
    {
      "id": "55443322-1100-9988-7766-554433221100",
      "type": "PARTICIPATING",
      "month": 12,
      "year": 2026,
      "value": 175
    }
  ]
}
```

### G. Módulo `Fastings` (Ofertas de Jejum)

| Método | Rota | Descrição | Status HTTP |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/fastings?year={year}` | Retorna série mensal de arrecadação/gastos, média anual, meta anual e acumulado de doadores únicos | `200` |
| `POST` | `/api/fastings` | Registra o fechamento mensal de jejum | `201`, `400`, `409` |
| `PUT` | `/api/fastings/{id}` | Atualiza os valores de um mês já cadastrado | `200`, `400`, `404` |
| `DELETE` | `/api/fastings/{id}` | Remove logicamente o fechamento mensal | `204`, `404` |

**Payload de Entrada (`POST /api/fastings`):**

```json
{
  "month": 12,
  "year": 2026,
  "collectedValue": 5200.00,
  "expenseValue": 1850.50,
  "donorsCount": 42,
  "firstDonation": 3,
  "timesMonth": 28
}
```

**Exemplo de Resposta (`GET /api/fastings?year=2026` — `200 OK`):**

```json
{
  "year": 2026,
  "annualTarget": 5000.00,
  "annualCollectionAverage": 4890.00,
  "accumulatedUniqueDonors": 68,
  "items": [
    {
      "id": "77889900-aabb-ccdd-eeff-112233445566",
      "month": 12,
      "year": 2026,
      "collectedValue": 5200.00,
      "expenseValue": 1850.50,
      "donorsCount": 42,
      "firstDonation": 3,
      "timesMonth": 28
    }
  ]
}
```

---

## 3. Integrações e Geração de Arquivos

* **Geração de Convite em PDF (MVP — Fase 1):** O endpoint `GET /api/speakers/{id}/invitation/pdf` executa a renderização server-side via Playwright for Java (Chromium) lendo os arquivos estáticos `invitation.html` e `invitation.css` versionados no projeto, substituindo os placeholders (`{{nome}}`, `{{data}}`, `{{tema}}`, `{{posicao}}`) e retornando o stream binário `application/pdf` com header `Content-Disposition: attachment; filename="convite-discurso.pdf"`.

* **Webhooks e APIs Externas (Fases 2 e 3):** Nenhum webhook externo estará ativo no MVP local. Para as etapas futuras, ficam reservadas as rotas:

  * `POST /api/meetings/{id}/export-drive` (Fase 2 — exportação de ata para Google Docs).

  * `POST /api/chat/ask` (Fase 3 — consulta analítica via Gemini API com fallback OpenRouter).

  * `POST /api/webhooks/whatsapp` (Fase 3 — recebimento de eventos assíncronos do gateway de mensagens com validação de token/assinatura no header).

---

## 4. Implementação dos contratos em Java

* Usar `@RestController` com rotas `/api/...`, `@RequestBody @Valid` e `@RequestParam` para filtros. `List<Integer> years` deve aceitar o formato CSV definido no contrato; validar lista não vazia e meses entre 1 e 12.
* UUIDs: `java.util.UUID`; datas: `LocalDate`; valores monetários e metas decimais: `BigDecimal`; contagens: `Integer` em requests e `long`/`Long` nas agregações quando necessário. Enums serializados pelos nomes existentes.
* DTOs `record` nos pacotes `schema`. Usar `@NotNull` também nos campos numéricos obrigatórios para evitar interpretar ausência como zero. Mapear explicitamente a entidade para o DTO.
* `ResponseEntity` para status 200/201/204, e `application/pdf` com `Content-Disposition` para o convite. Nunca retornar entidades Hibernate diretamente.
* O advice traduz `MethodArgumentNotValidException`, falhas de binding e JSON inválido em 400; recurso ausente em 404; violações de índices únicos conhecidos em 409; falhas inesperadas em 500 sem stack trace na resposta. Em segurança, handlers próprios também seguem o formato (401/403).
* Swagger UI: `/swagger-ui/index.html`; especificação gerada: `/v3/api-docs`. Configurar `springdoc.api-docs.version=OPENAPI_3_0` para manter compatibilidade com o contrato versionado. Em CI, comparar rotas, métodos, schemas e status documentados. O YAML abaixo é o contrato de referência original, com a URL adaptada e respostas de erro complementadas (400/404/409/500); não foi gerado de uma aplicação em execução.

## 5. Especificação OpenAPI 3.0 (YAML)

```yaml
openapi: 3.0.3
info:
  title: Projeto Ala API
  version: 1.0.0
  description: API REST modular por domínio para gestão de metas, discursantes e indicadores da Ala (MVP Local).
servers:
- url: http://localhost:8080
  description: Servidor local Spring Boot
tags:
- name: Dashboard
- name: Targets
- name: Speakers
- name: Sacraments
- name: Baptisms
- name: FollowUps
- name: Fastings
paths:
  /api/dashboard/gauges:
    get:
      tags:
      - Dashboard
      summary: Obtém os 6 medidores calculados para o mês e ano selecionados
      parameters:
      - name: year
        in: query
        required: true
        schema:
          type: integer
          example: 2026
      - name: month
        in: query
        required: true
        schema:
          type: integer
          minimum: 1
          maximum: 12
          example: 12
      responses:
        '200':
          description: Lista de medidores consolidados
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/DashboardGaugesResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/targets:
    get:
      tags:
      - Targets
      summary: Lista metas anuais por ano
      parameters:
      - name: year
        in: query
        required: true
        schema:
          type: integer
          example: 2026
      responses:
        '200':
          description: Lista de metas
          content:
            application/json:
              schema:
                type: array
                items:
                  $ref: '#/components/schemas/TargetResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    post:
      tags:
      - Targets
      summary: Cadastra uma nova meta anual
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateTargetRequest'
      responses:
        '201':
          description: Meta criada
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/TargetResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '409':
          description: Meta já existente para o indicador e ano
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/targets/{id}:
    put:
      tags:
      - Targets
      summary: Atualiza uma meta anual
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpdateTargetRequest'
      responses:
        '200':
          description: Meta atualizada
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/TargetResponse'
        '404':
          description: Meta não encontrada
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '409':
          description: Conflito de regra de negócio
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    delete:
      tags:
      - Targets
      summary: Exclui logicamente uma meta anual
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      responses:
        '204':
          description: Meta removida
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/speakers:
    get:
      tags:
      - Speakers
      summary: Lista discursantes do ano com última vez e contagem anual calculadas
      parameters:
      - name: year
        in: query
        required: true
        schema:
          type: integer
          example: 2026
      responses:
        '200':
          description: Lista de discursantes
          content:
            application/json:
              schema:
                type: array
                items:
                  $ref: '#/components/schemas/SpeakerResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    post:
      tags:
      - Speakers
      summary: Cadastra um discursante
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateSpeakerRequest'
      responses:
        '201':
          description: Discursante cadastrado
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/SpeakerResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/speakers/{id}:
    put:
      tags:
      - Speakers
      summary: Atualiza dados de um discursante
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpdateSpeakerRequest'
      responses:
        '200':
          description: Discursante atualizado
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/SpeakerResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    delete:
      tags:
      - Speakers
      summary: Exclui logicamente um discursante
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      responses:
        '204':
          description: Discursante removido
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/speakers/{id}/invitation/pdf:
    get:
      tags:
      - Speakers
      summary: Gera e baixa o PDF do convite do discursante
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      responses:
        '200':
          description: Arquivo PDF do convite
          content:
            application/pdf:
              schema:
                type: string
                format: binary
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/sacraments:
    get:
      tags:
      - Sacraments
      summary: Obtém frequências diárias e médias mensais para um ou mais anos
      parameters:
      - name: years
        in: query
        required: true
        schema:
          type: array
          items:
            type: integer
        style: form
        explode: false
      responses:
        '200':
          description: Dados diários e médias mensais
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/SacramentSummaryResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    post:
      tags:
      - Sacraments
      summary: Registra frequência de uma reunião sacramental
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertSacramentRequest'
      responses:
        '201':
          description: Frequência registrada
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/SacramentItemResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/sacraments/{id}:
    put:
      tags:
      - Sacraments
      summary: Atualiza data e valor de uma frequência sacramental
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertSacramentRequest'
      responses:
        '200':
          description: Frequência atualizada
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/SacramentItemResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    delete:
      tags:
      - Sacraments
      summary: Exclui logicamente uma frequência sacramental
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      responses:
        '204':
          description: Frequência removida
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/baptisms:
    get:
      tags:
      - Baptisms
      summary: Obtém batismos do ano, agrupamento por organização e meta mensal dinâmica
      parameters:
      - name: year
        in: query
        required: true
        schema:
          type: integer
          example: 2026
      - name: organization
        in: query
        required: false
        schema:
          $ref: '#/components/schemas/OrganizationEnum'
      responses:
        '200':
          description: Resumo e lista nominal de batismos
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/BaptismSummaryResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    post:
      tags:
      - Baptisms
      summary: Registra um novo batismo
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertBaptismRequest'
      responses:
        '201':
          description: Batismo registrado
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/BaptismItemResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/baptisms/{id}:
    put:
      tags:
      - Baptisms
      summary: Atualiza um registro de batismo
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertBaptismRequest'
      responses:
        '200':
          description: Batismo atualizado
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    delete:
      tags:
      - Baptisms
      summary: Exclui logicamente um registro de batismo
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      responses:
        '204':
          description: Batismo removido
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/follow-ups:
    get:
      tags:
      - FollowUps
      summary: Obtém registros mensais de Membros Participantes, Retornando ou Recomendações
      parameters:
      - name: year
        in: query
        required: true
        schema:
          type: integer
          example: 2026
      - name: group
        in: query
        required: true
        schema:
          type: string
          enum:
          - PARTICIPATING
          - RETURNING
          - RECOMMENDATIONS
      responses:
        '200':
          description: Série mensal e referências de meta/média
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/FollowUpSummaryResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    post:
      tags:
      - FollowUps
      summary: Registra um indicador mensal de FollowUp
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertFollowUpRequest'
      responses:
        '201':
          description: Registro criado
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '409':
          description: Conflito de regra de negócio
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/follow-ups/{id}:
    put:
      tags:
      - FollowUps
      summary: Atualiza um registro mensal de FollowUp
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertFollowUpRequest'
      responses:
        '200':
          description: Registro atualizado
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '409':
          description: Conflito de regra de negócio
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    delete:
      tags:
      - FollowUps
      summary: Exclui logicamente um registro mensal
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      responses:
        '204':
          description: Registro removido
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/fastings:
    get:
      tags:
      - Fastings
      summary: Obtém dados mensais de jejum, média anual, meta e doadores únicos acumulados
      parameters:
      - name: year
        in: query
        required: true
        schema:
          type: integer
          example: 2026
      responses:
        '200':
          description: Resumo anual e mensal de jejum
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/FastingSummaryResponse'
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    post:
      tags:
      - Fastings
      summary: Registra o fechamento mensal de jejum
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertFastingRequest'
      responses:
        '201':
          description: Registro criado
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '409':
          description: Conflito de regra de negócio
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
  /api/fastings/{id}:
    put:
      tags:
      - Fastings
      summary: Atualiza o fechamento mensal de jejum
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/UpsertFastingRequest'
      responses:
        '200':
          description: Registro atualizado
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '409':
          description: Conflito de regra de negócio
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
    delete:
      tags:
      - Fastings
      summary: Exclui logicamente um fechamento mensal de jejum
      parameters:
      - name: id
        in: path
        required: true
        schema:
          type: string
          format: uuid
      responses:
        '204':
          description: Registro removido
        '400':
          description: Dados inválidos
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '404':
          description: Recurso não encontrado
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
        '500':
          description: Erro interno
          content:
            application/problem+json:
              schema:
                $ref: '#/components/schemas/ProblemDetail'
components:
  schemas:
    IndicatorTypeEnum:
      type: string
      enum:
      - SACRAMENT
      - BAPTISM
      - PARTICIPATING_MEMBERS
      - RETURNING_MEMBERS
      - RECOMMENDATIONS
      - FASTING
    OrganizationEnum:
      type: string
      enum:
      - ELDERES
      - SOCIEDADE_SOCORRO
      - RAPAZES
      - MOCAS
      - PRIMARIA
    FollowUpTypeEnum:
      type: string
      enum:
      - PARTICIPATING
      - RETURNING
      - RECOMMENDATION_TOTAL
      - RECOMMENDATION_LIMITED
      - RECOMMENDATION_ENDOWMENT
    DashboardGaugesResponse:
      type: object
      properties:
        year:
          type: integer
        month:
          type: integer
        gauges:
          type: array
          items:
            type: object
            properties:
              indicatorType:
                $ref: '#/components/schemas/IndicatorTypeEnum'
              label:
                type: string
              actualValue:
                type: number
              targetValue:
                type: number
                nullable: true
              percentage:
                type: number
              hasTarget:
                type: boolean
              hasData:
                type: boolean
    CreateTargetRequest:
      type: object
      required:
      - indicatorType
      - value
      - year
      properties:
        indicatorType:
          $ref: '#/components/schemas/IndicatorTypeEnum'
        value:
          type: number
          minimum: 0.01
        year:
          type: integer
    UpdateTargetRequest:
      type: object
      required:
      - value
      - year
      properties:
        value:
          type: number
          minimum: 0.01
        year:
          type: integer
    TargetResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        indicatorType:
          $ref: '#/components/schemas/IndicatorTypeEnum'
        value:
          type: number
        year:
          type: integer
    CreateSpeakerRequest:
      type: object
      required:
      - name
      - speechDate
      - theme
      - position
      properties:
        name:
          type: string
        speechDate:
          type: string
          format: date
        theme:
          type: string
        position:
          type: integer
    UpdateSpeakerRequest:
      type: object
      required:
      - name
      - speechDate
      - theme
      - position
      properties:
        name:
          type: string
        speechDate:
          type: string
          format: date
        theme:
          type: string
        position:
          type: integer
    SpeakerResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        name:
          type: string
        speechDate:
          type: string
          format: date
        theme:
          type: string
        position:
          type: integer
        lastSpeechDate:
          type: string
          format: date
          nullable: true
        countInYear:
          type: integer
    UpsertSacramentRequest:
      type: object
      required:
      - meetingDate
      - value
      properties:
        meetingDate:
          type: string
          format: date
        value:
          type: integer
          minimum: 0
    SacramentItemResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        meetingDate:
          type: string
          format: date
        value:
          type: integer
        month:
          type: integer
        year:
          type: integer
    SacramentSummaryResponse:
      type: object
      properties:
        items:
          type: array
          items:
            $ref: '#/components/schemas/SacramentItemResponse'
        yearlySummaries:
          type: array
          items:
            type: object
            properties:
              year:
                type: integer
              annualAverage:
                type: number
              annualTarget:
                type: number
                nullable: true
              monthlyAverages:
                type: array
                items:
                  type: object
                  properties:
                    month:
                      type: integer
                    average:
                      type: number
    UpsertBaptismRequest:
      type: object
      required:
      - personName
      - month
      - year
      - organization
      properties:
        personName:
          type: string
        month:
          type: integer
          minimum: 1
          maximum: 12
        year:
          type: integer
        organization:
          $ref: '#/components/schemas/OrganizationEnum'
    BaptismItemResponse:
      type: object
      properties:
        id:
          type: string
          format: uuid
        personName:
          type: string
        month:
          type: integer
        year:
          type: integer
        organization:
          $ref: '#/components/schemas/OrganizationEnum'
    BaptismSummaryResponse:
      type: object
      properties:
        year:
          type: integer
        annualTarget:
          type: integer
          nullable: true
        totalCompleted:
          type: integer
        dynamicMonthlyTarget:
          type: integer
          nullable: true
        byOrganization:
          type: array
          items:
            type: object
            properties:
              organization:
                $ref: '#/components/schemas/OrganizationEnum'
              count:
                type: integer
        monthlyProgress:
          type: array
          items:
            type: object
            properties:
              month:
                type: integer
              completed:
                type: integer
              accumulatedCompleted:
                type: integer
              monthlyTarget:
                type: integer
                nullable: true
              accumulatedTarget:
                type: integer
                nullable: true
        items:
          type: array
          items:
            $ref: '#/components/schemas/BaptismItemResponse'
    UpsertFollowUpRequest:
      type: object
      required:
      - type
      - month
      - year
      - value
      properties:
        type:
          $ref: '#/components/schemas/FollowUpTypeEnum'
        month:
          type: integer
          minimum: 1
          maximum: 12
        year:
          type: integer
        value:
          type: integer
          minimum: 0
    FollowUpSummaryResponse:
      type: object
      properties:
        year:
          type: integer
        group:
          type: string
        annualTarget:
          type: number
          nullable: true
        annualAverage:
          type: number
        items:
          type: array
          items:
            type: object
            properties:
              id:
                type: string
                format: uuid
              type:
                $ref: '#/components/schemas/FollowUpTypeEnum'
              month:
                type: integer
              year:
                type: integer
              value:
                type: integer
    UpsertFastingRequest:
      type: object
      required:
      - month
      - year
      - collectedValue
      - expenseValue
      - donorsCount
      - firstDonation
      - timesMonth
      properties:
        month:
          type: integer
          minimum: 1
          maximum: 12
        year:
          type: integer
        collectedValue:
          type: number
          minimum: 0
        expenseValue:
          type: number
          minimum: 0
        donorsCount:
          type: integer
          minimum: 0
        firstDonation:
          type: integer
          minimum: 0
        timesMonth:
          type: integer
          minimum: 0
    FastingSummaryResponse:
      type: object
      properties:
        year:
          type: integer
        annualTarget:
          type: number
          nullable: true
        annualCollectionAverage:
          type: number
        accumulatedUniqueDonors:
          type: integer
        items:
          type: array
          items:
            type: object
            properties:
              id:
                type: string
                format: uuid
              month:
                type: integer
              year:
                type: integer
              collectedValue:
                type: number
              expenseValue:
                type: number
              donorsCount:
                type: integer
              firstDonation:
                type: integer
              timesMonth:
                type: integer
    ProblemDetail:
      type: object
      properties:
        type:
          type: string
        title:
          type: string
        status:
          type: integer
        detail:
          type: string
        instance:
          type: string
        errors:
          type: object
          additionalProperties:
            type: array
            items:
              type: string
      required:
      - title
      - status
```