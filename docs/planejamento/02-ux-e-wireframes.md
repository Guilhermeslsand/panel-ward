# UX e Wireframes Estruturais — Sistema de Gestão e Indicadores da Ala (Etapa 2)

> Revisão 2 — baseline Java + Spring Boot | 12/12/2026

## Parte 1: Fluxos de Usuário (User Flows)

### 1. Configuração de Metas e Leitura do Painel Inicial (Mês/Ano)
* **Caminho Feliz:**
  1. Ao abrir a **Página Inicial**, o sistema seleciona automaticamente o **Mês e o Ano correntes** (ex.: `Dezembro / 2026`).
  2. O sistema agrega automaticamente os registros lançados nas tabelas dos 6 módulos (`Sacramental`, `Batismos`, `Membros Participantes`, `Membros Retornando`, `Recomendações` e `Jejum`) referentes ao **mês e ano selecionados** e cruza com as metas cadastradas em **Metas Anuais**.
  3. Caso deseje cadastrar ou ajustar alvos, o usuário clica em **Gerenciar Metas**, seleciona o **Ano**, escolhe o **Indicador**, informa o **Valor da Meta** e salva.
  4. Ao alternar o **Seletor de Mês** ou o **Seletor de Ano** no topo da Página Inicial, os 6 relógios (*gauges*) e a tabela consolidada abaixo são recalculados instantaneamente para refletir o desempenho daquele período específico.
* **Estados de Exceção:**
  * **Mês sem lançamentos nas tabelas de origem:** O medidor correspondente exibe `0` (ou `R$ 0,00` no Jejum) frente à meta de referência, com aviso discreto *"Sem lançamento em [Mês/Ano]"* e atalho direto para a tela de registro daquele módulo.
  * **Ano sem meta cadastrada:** O medidor exibe o valor realizado apurado no mês, substitui o percentual por *"Meta não definida"* e exibe botão de ação direta **Cadastrar Metas de [Ano]**.
  * **Erro de validação (CRUD de Metas):** Impedir valores negativos ou zero para metas e bloquear duplicidade para o mesmo indicador no mesmo ano (exibindo alerta inline com atalho para editar a meta existente).
  * **Loading:** Exibir *skeletons* nos cards de relógios e nas linhas da tabela durante a consulta ao banco local.
  * **Erro de conexão local:** Exibir banner superior discreto informando falha de comunicação com a API local e botão **Tentar novamente**.

---

### 2. Gestão de Discursantes e Geração de Convite
* **Caminho Feliz:**
  1. O usuário acessa **Discursantes**, filtra pelo **Ano** desejado e clica em **+ Novo Discursante**.
  2. Preenche **Nome**, **Data do Discurso**, **Tema** e **Posição** (ex.: *1º Orador*, *2º Orador*, *Jovem*) e confirma.
  3. O sistema insere o registro na tabela e calcula automaticamente **Última Vez** (data do discurso mais recente anterior a esse registro) e **Vez no Ano** (quantidade de discursos daquela pessoa no ano selecionado).
  4. Para convidar, o usuário clica no ícone **Gerar Convite** na linha do discursante; o sistema abre um modal com o texto padrão preenchido com os dados daquela pessoa e oferece o botão **Copiar Convite**.
  5. Para editar dados (`Nome`, `Data`, `Tema`) ou personalizar o texto padrão, o usuário utiliza os botões **Editar** na tabela ou **Editar Template** no cabeçalho.
* **Estados de Exceção:**
  * **Erro de validação:** Campos `Nome` e `Data` obrigatórios; alerta visual (não bloqueante) caso já exista discursante cadastrado na mesma data e posição.
  * **Empty state:** Tabela vazia para o ano filtrado exibindo *"Nenhum discursante registrado em [Ano]"* e botão **Cadastrar Primeiro Discursante**.
  * **Loading:** *Skeleton* nas linhas da tabela enquanto recalcula o histórico de `ultima_vez` e `vez_no_ano`.
  * **Erro de API local:** Toast de erro caso a gravação do discursante ou do template falhe, mantendo os dados digitados no formulário sem perda.

---

### 3. Frequência Sacramental
* **Caminho Feliz:**
  1. O usuário acessa **Sacramental**, informa **Data** e **Quantidade de Presentes** no formulário rápido e salva (`POST`).
  2. O novo ponto atualiza imediatamente o **Gráfico Diário**, o **Gráfico de Média Mensal** e a tabela inferior.
  3. No Gráfico Diário, o usuário seleciona um ou mais anos no filtro e alterna entre **Modo Sequencial** (linha contínua cronológica) e **Comparação Ano a Ano** (linhas sobrepostas por semana/mês do ano).
  4. Para corrigir um número, clica em **Editar** na tabela, ajusta os valores no modal e confirma (`PUT`).
* **Estados de Exceção:**
  * **Erro de validação:** Não permitir data futura distante sem confirmação, impedir quantidade negativa ou vazia e alertar se já houver lançamento naquela mesma data.
  * **Empty state:** Área dos gráficos exibindo mensagem *"Registre a primeira reunião sacramental para visualizar a evolução"* quando não houver dados no(s) ano(s) selecionado(s).
  * **Loading:** Indicador de carregamento dentro do container dos gráficos ao trocar a seleção de múltiplos anos.
  * **Erro de API local:** Mensagem de erro dentro do modal de edição (`PUT`) sem fechar a janela, permitindo reenvio imediato.

---

### 4. Batismos
* **Caminho Feliz:**
  1. O usuário acessa **Batismos** e registra um novo batismo informando **Nome**, **Mês/Ano** e **Organização** (*Élderes*, *Sociedade de Socorro*, *Rapazes*, *Moças* ou *Primária*).
  2. O sistema atualiza o **Gráfico de Barras por Organização**, o **Gráfico Mês a Mês** e a **Lista Nominal**.
  3. Ao visualizar o ano corrente, o painel exibe o cálculo inteiro da **Meta Mensal Restante** ($\lceil (\text{Meta Anual} - \text{Realizados}) / \text{Meses Restantes} \rceil$) e permite alternar o gráfico mensal entre **Modo Mensal** e **Modo Acumulado** (realizado acumulado vs. curva da meta acumulada até dezembro).
* **Estados de Exceção:**
  * **Erro de validação:** Exigir seleção de uma das 5 organizações fixas, nome não vazio e mês/ano válido. Se não houver meta cadastrada para o ano atual, exibir *"Meta não definida"* no card de meta mensal dinâmica em vez de `NaN` ou `0`.
  * **Empty state:** Lista nominal e gráficos exibindo *"Nenhum batismo registrado para os filtros selecionados"*.
  * **Loading:** *Skeleton* nos gráficos e na lista nominal ao trocar filtro de organização ou ano.
  * **Erro de API local:** Toast vermelho informando falha ao salvar batismo e preservando os campos preenchidos.

---

### 5. Indicadores Mensais (Membros Participantes, Membros Retornando e Recomendações)
* **Caminho Feliz:**
  1. O usuário acessa o módulo desejado (**Membros Participantes**, **Membros Retornando** ou **Recomendações**), seleciona o **Mês/Ano** e informa o **Valor** (em Recomendações, seleciona também o **Tipo**: *Total*, *Limitadas* ou *Investidura*).
  2. Ao salvar, o gráfico evolutivo mês a mês atualiza a série histórica, recalculando a **Média do Ano** e exibindo a **Reta da Meta Anual** como referência.
* **Estados de Exceção:**
  * **Erro de validação:** Impedir valores negativos e evitar duplicidade silenciosa no mesmo mês/ano (e mesmo tipo, no caso de Recomendações), perguntando se deseja sobrescrever ou editar o registro existente.
  * **Empty state:** Gráfico com apenas a reta da meta anual (se cadastrada) e aviso *"Sem lançamentos mensais para [Ano]"*.
  * **Loading:** *Skeleton* no card do gráfico e na tabela mensal durante a troca de ano.
  * **Erro de API local:** Alerta inline abaixo do formulário informando falha na gravação local.

---

### 6. Ofertas de Jejum
* **Caminho Feliz:**
  1. O usuário acessa **Jejum**, preenche o formulário mensal com **Mês/Ano**, **Quantidade de Doadores**, **Valor Arrecadado**, **Valor Gasto**, **Doadores de 1ª Vez no Mês** e **Doadores Recorrentes (todos os meses)** e salva.
  2. O sistema atualiza os cards superiores (**Média Anual**, **Meta Anual** e **Acumulado de Doadores Únicos no Ano**), o **Gráfico de Linha de Gastos por Mês** e o **Gráfico de Arrecadação por Mês** (com reta da meta).
* **Estados de Exceção:**
  * **Erro de validação:** Validar que *Doadores de 1ª Vez* e *Doadores Recorrentes* não sejam maiores que o *Total de Doadores no Mês*, e bloquear valores monetários negativos.
  * **Empty state:** Exibir zeros formatados (`R$ 0,00` e `0 doadores`) nos cards resumo e estado vazio nos gráficos até o primeiro lançamento mensal.
  * **Loading:** *Skeleton* nos dois gráficos e nos cards de resumo financeiro ao alternar o ano.
  * **Erro de API local:** Banner de erro com preservação dos valores monetários digitados.

---

## Parte 2: Regra de Apuração Automática dos Medidores (Página Inicial)

Os 6 relógios da Página Inicial leem dinamicamente os dados consolidados das demais tabelas filtrados pelo **Mês e Ano selecionados** no cabeçalho:

| Medidor na Tela Inicial | Tabela de Origem | Cálculo do Valor Realizado no Mês | Meta de Comparação |
| :--- | :--- | :--- | :--- |
| **Sacramental** | `Sacrament` | Média aritmética do campo `value` das reuniões sacramentais registradas no mês/ano selecionado | Meta anual de Sacramental cadastrada em `Target` |
| **Batismos** | `Baptism` | Contagem de registros de batismo no mês/ano selecionado | Meta mensal dinâmica inteira calculada para atingir o alvo anual de `Target` |
| **Membros Participantes** | `FollowUp` (`PARTICIPATING`) | Campo `value` do registro correspondente ao mês/ano selecionado | Meta anual de Membros Participantes cadastrada em `Target` |
| **Membros Retornando** | `FollowUp` (`RETURNING`) | Campo `value` do registro correspondente ao mês/ano selecionado | Meta anual de Membros Retornando cadastrada em `Target` |
| **Recomendações** | `FollowUp` (`RECOMMENDATION`) | Soma (ou valor do tipo `Total`) dos registros no mês/ano selecionado | Meta anual de Recomendações cadastrada em `Target` |
| **Ofertas de Jejum** | `Fasting` | Campo `value` (valor arrecadado) do registro do mês/ano selecionado | Meta anual de Jejum cadastrada em `Target` |

---

## Parte 3: Arquitetura de Navegação e Wireframes Estruturais

### Estrutura Global (Shell da Aplicação)

```text
+----------------------------------------------------------------------------------+
| [LOGO / NOME DA ALA]                                     [Modo Local • Offline]  |
+------------------------+---------------------------------------------------------+
| MENU LATERAL           | ÁREA DE CONTEÚDO PRINCIPAL                              |
|                        |                                                         |
| > Página Inicial       |  [Cabeçalho da Tela]              [Filtros de Período]  |
| > Metas Anuais         |  -----------------------------------------------------  |
| > Discursantes         |                                                         |
| > Sacramental          |  [Área de Ações / Formulário Rápido]                    |
| > Batismos             |                                                         |
| > Membros Participantes|  [Gráficos / Indicadores Visuais]                       |
| > Membros Retornando   |                                                         |
| > Recomendações        |  [Tabela de Registros e Ações]                          |
| > Jejum                |                                                         |
|                        |                                                         |
| --- Em Breve ---       |                                                         |
|   Frequência (JSON)    |                                                         |
|   Atas de Reunião      |                                                         |
|   Chat Analítico IA    |                                                         |
|   WhatsApp             |                                                         |
+------------------------+---------------------------------------------------------+
```

---

### Tela 1: Página Inicial (Indicadores)

```text
+----------------------------------------------------------------------------------+
| Painel de Indicadores          [Mês: Dezembro v] [Ano: 2026 v]  [Gerenciar Metas] |
+----------------------------------------------------------------------------------+
|                                                                                  |
|  +-----------------------+  +-----------------------+  +-----------------------+  |
|  | SACRAMENTAL           |  | BATISMOS              |  | MEMBROS PARTICIPANTES |  |
|  |     (  78%  )         |  |     (  67%  )         |  |     (  85%  )         |  |
|  | Realizado (Média Mês):|  | Realizado no Mês: 2   |  | Realizado no Mês: 170 |  |
|  | 156 / Meta: 200       |  | Meta do Mês: 3        |  | Meta: 200             |  |
|  +-----------------------+  +-----------------------+  +-----------------------+  |
|                                                                                  |
|  +-----------------------+  +-----------------------+  +-----------------------+  |
|  | MEMBROS RETORNANDO    |  | RECOMENDAÇÕES         |  | OFERTAS DE JEJUM      |  |
|  |     (  50%  )         |  |     (  90%  )         |  |     ( 104%  )         |  |
|  | Realizado no Mês: 5   |  | Realizado no Mês: 45  |  | Arrecadado: R$ 5.200  |  |
|  | Meta: 10              |  | Meta: 50              |  | Meta: R$ 5.000        |  |
|  +-----------------------+  +-----------------------+  +-----------------------+  |
|                                                                                  |
|  TABELA CONSOLIDADA DE METAS — DEZEMBRO / 2026                                   |
|  +-----------------------+--------------+---------------+------------+----------+ |
|  | Indicador             | Realizado    | Meta Ref.     | Progresso  | Ação     | |
|  +-----------------------+--------------+---------------+------------+----------+ |
|  | Sacramental           | 156 (média)  | 200           | 78%        | Abrir >  | |
|  | Batismos              | 2            | 3 (meta mês)  | 67%        | Abrir >  | |
|  | Membros Participantes | 170          | 200           | 85%        | Abrir >  | |
|  | Membros Retornando    | 5            | 10            | 50%        | Abrir >  | |
|  | Recomendações         | 45           | 50            | 90%        | Abrir >  | |
|  | Ofertas de Jejum      | R$ 5.200,00  | R$ 5.000,00   | 104%       | Abrir >  | |
|  +-----------------------+--------------+---------------+------------+----------+ |
+----------------------------------------------------------------------------------+
```

---

### Tela 2: Gestão de Metas Anuais (CRUD)
* **Cabeçalho:** Título *"Metas Anuais"*, **Seletor de Ano** e botão **+ Nova Meta**.
* **Formulário / Modal de Cadastro e Edição:**
  * Campos: `Ano` (numérico), `Indicador` (select: *Sacramental*, *Batismo*, *Membros Participantes*, *Membros Retornando*, *Recomendações*, *Jejum*), `Valor da Meta` (numérico).
  * Ações: `Salvar Meta` e `Cancelar`.
* **Tabela de Metas Cadastradas:**
  * Colunas: `Indicador` | `Ano` | `Valor Alvo` | `Ações [Editar | Excluir]`.
* **Feedbacks:** Modal de confirmação antes de excluir uma meta; toast de sucesso ao salvar/atualizar.

---

### Tela 3: Discursantes
* **Cabeçalho:** Título *"Escala de Discursantes"*, **Seletor de Ano**, botão secundário **Editar Template de Convite** e botão primário **+ Novo Discursante**.
* **Formulário / Modal de Cadastro e Edição:**
  * Campos no cadastro: `Nome` (texto), `Data` (date picker), `Tema` (texto), `Posição` (select/texto: *1º Orador*, *2º Orador*, *Jovem*, etc.).
  * Campos na edição: `Nome`, `Data`, `Tema`.
* **Tabela de Discursantes:**
  * Colunas: `Data` | `Nome` | `Tema` | `Posição` | `Última Vez` (calculado) | `Vez no Ano` (badge numérico) | `Ações [Gerar Convite | Editar | Excluir]`.
* **Modal 1 — Template de Convite:**
  * `Textarea` editável com tags clicáveis para inserir placeholders (`{{nome}}`, `{{data}}`, `{{tema}}`, `{{posicao}}`) + botão `Salvar Template`.
* **Modal 2 — Convite Gerado:**
  * Caixa de texto somente leitura com o convite renderizado + botão primário **Copiar Texto** (muda para *"Copiado!"* por 2 segundos ao clicar).

---

### Tela 4: Frequência Sacramental
* **Cabeçalho:** Título *"Frequência Sacramental"* e botão primário **+ Registrar Frequência**.
* **Barra de Cadastro Rápido:**
  * Campos: `Data da Reunião` (`DD/MM/AAAA`), `Quantidade de Presentes` (inteiro) e botão `Adicionar`.
* **Bloco Gráfico 1 — Frequência Diária:**
  * Controles no topo do card: **Multi-select de Anos** (chips selecionáveis, ex.: `2025`, `2026`) + **Switch de Modo** (`Sequencial` vs. `Comparação Ano a Ano`).
  * Área do gráfico: Gráfico de linhas com tooltip exibindo data exata e total de presentes.
* **Bloco Gráfico 2 — Média Mensal e Comparativo:**
  * Controles: **Multi-select de Anos** + badges resumo exibindo **Média de cada ano selecionado** e **Meta do Ano Atual**.
  * Área do gráfico: Barras agrupadas por mês (Jan–Dez) + linha horizontal tracejada indicando a **Meta Anual**.
* **Bloco Inferior — Tabela de Registros:**
  * Filtros rápidos por Ano e Mês.
  * Colunas: `Data` | `Ano` | `Mês` | `Valor` | `Ações [Editar (abre Modal PUT) | Excluir]`.

---

### Tela 5: Batismos
* **Cabeçalho:** Título *"Acompanhamento de Batismos"* e **Seletor de Ano**.
* **Faixa de KPIs (Destaque do Ano Selecionado):**
  * Card 1: `Total Realizado no Ano` vs. `Meta Anual`.
  * Card 2 (exibido no ano corrente): `Meta Mensal Dinâmica` (ex.: *"3 batismos/mês nos próximos X meses para atingir a meta"* — sempre número inteiro).
* **Formulário Rápido de Registro:**
  * Campos: `Nome do Batizado` (texto), `Mês/Ano` (month picker), `Organização` (select fixo: *Élderes*, *Sociedade de Socorro*, *Rapazes*, *Moças*, *Primária*) + botão `Registrar`.
* **Grid de Gráficos (2 Colunas):**
  * **Esquerda — Batismos por Organização:** Filtro de Organização (`Todas` ou específicas) + Gráfico de barras mostrando total por organização e total geral.
  * **Direita — Evolução Mês a Mês:** Switch `[Mensal | Acumulado]` + Gráfico de barras/linhas comparando **Batismos Realizados** vs. **Meta Mensal / Acumulada**.
* **Bloco Inferior — Lista Nominal de Batizados:**
  * Colunas: `Nome` | `Mês/Ano` | `Organização` | `Ações [Editar | Excluir]`.

---

### Tela 6 e Tela 7: Membros Participantes & Membros Retornando
*(Ambas seguem a mesma estrutura de wireframe, cada uma em sua respectiva rota do menu com seus próprios dados e metas).*
* **Cabeçalho:** Título do módulo (*"Membros Participantes"* ou *"Membros Retornando"*) e **Seletor de Ano**.
* **Barra de Registro Mensal:**
  * Campos: `Mês/Ano` (month picker), `Quantidade` (inteiro) + botão `Salvar Lançamento`.
* **Cards Resumo:** `Meta do Ano` | `Média Mensal do Ano` | `Último Registro`.
* **Gráfico Principal (Mês a Mês):**
  * Gráfico de colunas ou linha (Jan–Dez) com duas linhas horizontais de referência: **Reta da Meta Anual** (tracejada) e **Reta da Média do Período** (pontilhada).
* **Tabela Histórica:**
  * Colunas: `Mês/Ano` | `Valor Registrado` | `Diferença para a Meta` | `Ações [Editar | Excluir]`.

---

### Tela 8: Recomendações do Templo
* **Cabeçalho:** Título *"Recomendações do Templo"* e **Seletor de Ano**.
* **Barra de Registro Mensal:**
  * Campos: `Mês/Ano` (month picker), `Tipo` (select: *Total*, *Limitadas*, *Investidura*), `Valor / Quantidade` (inteiro) + botão `Registrar`.
* **Gráfico Principal (Comparativo Mês a Mês):**
  * Gráfico de barras agrupadas (3 séries por mês: *Total*, *Limitadas* e *Investidura*) + linha horizontal de referência da **Meta Anual**.
* **Tabela Consolidada por Mês:**
  * Colunas: `Mês/Ano` | `Total` | `Limitadas` | `Investidura` | `Ações [Editar | Excluir]`.

---

### Tela 9: Ofertas de Jejum
* **Cabeçalho:** Título *"Ofertas de Jejum"* e **Seletor de Ano**.
* **Formulário de Registro Mensal (Grid Compacto):**
  * Campos: `Mês/Ano`, `Qtd. Doadores`, `Valor Arrecadado (R$)`, `Valor Gasto (R$)`, `Doadores 1ª Vez no Mês`, `Doadores Recorrentes (todos os meses)` + botão `Salvar Mês`.
* **Faixa de Cards Analíticos:**
  * Card 1: `Média Anual de Arrecadação (R$)`.
  * Card 2: `Meta Anual (R$)` e `% Atingido`.
  * Card 3: `Acumulado de Doadores Únicos no Ano` (total de pessoas que fizeram pelo menos uma doação no ano).
* **Grid de Gráficos (2 Colunas):**
  * **Esquerda — Arrecadação por Mês:** Gráfico de barras/linha (Jan–Dez) com **Reta da Meta Anual** e **Reta da Média Anual**.
  * **Direita — Gastos por Mês:** Gráfico de linha mostrando a evolução mensal das despesas de jejum.
* **Tabela Mensal Completa:**
  * Colunas: `Mês/Ano` | `Arrecadado` | `Gasto` | `Saldo` | `Doadores` | `1ª Vez` | `Recorrentes` | `Ações [Editar | Excluir]`.

---

## Parte 4: Integração com o backend Java

* Angular `HttpClient` consome a API Spring MVC em `http://localhost:8080/api` (configurável); Angular permanece em `http://localhost:4200`.
* DTOs Java são serializados em JSON camelCase pelo Jackson; datas civis usam `LocalDate` e ISO 8601. Os componentes não dependem das entidades JPA.
* O interceptor Angular trata `application/problem+json`, inclusive erros de validação por campo e conflitos HTTP 409. Preservar os dados digitados, os estados de loading e os feedbacks definidos nos fluxos acima.
* O endpoint de PDF da Etapa 5 devolve um `Blob` no Angular. A edição do template e a cópia de texto descritas nesta etapa permanecem registradas como divergência de escopo em relação às etapas 4, 5 e 7 (ver README).
