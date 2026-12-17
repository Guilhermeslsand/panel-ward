# Angular: guia do básico ao intermediário

Um material de estudo para entender como as partes do Angular se conectam e aplicar os conceitos em uma aplicação real.

**Referência:** documentação oficial consultada em dezembro de 2026. Os exemplos priorizam componentes standalone, Signals, APIs funcionais e blocos de controle modernos. A disponibilidade e os padrões de algumas APIs variam conforme a versão instalada. Consulte sua versão com `npx ng version`.

> **Como usar este guia:** os blocos são exemplos didáticos independentes, salvo quando indicado. Ajuste os caminhos dos imports e os endpoints para seu projeto. Antes de copiar um bloco, confira as dependências mostradas nele. Ao longo do material usaremos uma clínica veterinária como exemplo.

## Sumário

1. [O que é Angular?](#1-o-que-é-angular)
2. [Criando e entendendo um projeto](#2-criando-e-entendendo-um-projeto)
3. [Componentes e templates](#3-componentes-e-templates)
4. [Comunicação entre componentes](#4-comunicação-entre-componentes)
5. [Signals e estado reativo](#5-signals-e-estado-reativo)
6. [RxJS e Observables](#6-rxjs-e-observables)
7. [Signals e RxJS juntos](#7-signals-e-rxjs-juntos)
8. [Injeção de dependência](#8-injeção-de-dependência)
9. [Ciclo de vida](#9-ciclo-de-vida)
10. [Controle de fluxo e diretivas](#10-controle-de-fluxo-e-diretivas)
11. [Pipes](#11-pipes)
12. [Formulários reativos](#12-formulários-reativos)
13. [HTTP e integração com API](#13-http-e-integração-com-api)
14. [Rotas, guards e resolvers](#14-rotas-guards-e-resolvers)
15. [Interceptors](#15-interceptors)
16. [Estado da aplicação e NgRx](#16-estado-da-aplicação-e-ngrx)
17. [Detecção de mudanças e desempenho](#17-detecção-de-mudanças-e-desempenho)
18. [Testes](#18-testes)
19. [Segurança e acessibilidade](#19-segurança-e-acessibilidade)
20. [Organização de projeto](#20-organização-de-projeto)
21. [Erros frequentes e roteiro de estudo](#21-erros-frequentes-e-roteiro-de-estudo)
22. [Referências oficiais](#22-referências-oficiais)

---

## 1. O que é Angular?

Angular é um framework para construir aplicações web usando TypeScript. Além dos componentes de interface, ele oferece soluções integradas para roteamento, formulários, comunicação HTTP, injeção de dependência e testes.

Uma aplicação costuma seguir este fluxo:

1. Uma **rota** identifica qual tela deve ser exibida.
2. Um **componente** controla uma parte da tela e seu template.
3. Um **serviço** concentra lógica compartilhada ou comunicação com API.
4. O `HttpClient` envia uma requisição ao backend e retorna um `Observable`.
5. O estado muda e o Angular atualiza a interface.

**Comparação com seu backend FastAPI:** rotas no Angular organizam telas; rotas no FastAPI expõem endpoints HTTP. Um service Angular pode chamar uma API, mas regras críticas e validações de segurança devem continuar no backend.

### TypeScript em poucas palavras

TypeScript adiciona tipos ao JavaScript. Eles ajudam a encontrar erros durante o desenvolvimento, mas não validam automaticamente os dados vindos da API em tempo de execução.

```ts
export interface Consulta {
  id: number;
  animal: string;
  data: string; // Exemplo: "2027-03-10T14:00:00"
  observacoes?: string;
}

function mostrarAnimal(consulta: Consulta): string {
  return consulta.animal;
}
```

`?` indica uma propriedade opcional. Interfaces descrevem formatos; são removidas na compilação para JavaScript. Se precisar garantir o formato recebido em tempo de execução, valide-o explicitamente.

## 2. Criando e entendendo um projeto

Instale uma versão de Node.js compatível com a versão do Angular desejada, conforme a [tabela oficial de compatibilidade](https://angular.dev/reference/versions). Um gerenciador de versões de Node pode facilitar projetos com requisitos diferentes.

```bash
# Cria o projeto sem instalar o Angular CLI globalmente.
npx @angular/cli new clinica-web
cd clinica-web

# Inicia o servidor de desenvolvimento.
npm start

# Usa o CLI instalado no projeto.
npx ng version
npx ng generate component features/consultas/consulta-list
npx ng generate service features/consultas/consulta

# Compila o projeto para distribuição.
npm run build
```

O comando de criação pode perguntar sobre opções como CSS e roteamento, dependendo da versão do CLI. Execute os comandos `npx ng ...` dentro do projeto. `npx` resolve o executável local; ao criar um projeto com `npx @angular/cli`, ele pode baixar o pacote necessário para esse comando. Uma instalação global não é obrigatória.

Arquivos típicos, cujos nomes podem variar conforme a versão e as opções do CLI:

```text
clinica-web/
├── angular.json        # Configuração de build, testes e projeto
├── package.json        # Dependências e scripts npm
├── tsconfig.json       # Configuração do TypeScript
└── src/
    ├── main.ts         # Inicialização da aplicação
    ├── index.html      # Documento HTML principal
    ├── styles.css      # Estilos globais
    └── app/
        ├── app.ts      # Componente raiz; pode ser app.component.ts
        ├── app.config.ts
        └── app.routes.ts
```

A diferença entre `consulta-list.ts` e `consulta-list.component.ts` é uma convenção de nomes gerada ou escolhida na configuração; ambos podem representar componentes Angular. Leia o decorador `@Component` para identificar seu papel.

### Inicialização standalone

```ts
// main.ts
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { AppComponent } from './app/app.component';
import { routes } from './app/app.routes';

bootstrapApplication(AppComponent, {
  providers: [provideRouter(routes), provideHttpClient()],
}).catch((error: unknown) => console.error(error));
```

`bootstrapApplication` inicializa o componente raiz. Os providers disponibilizam o roteador e o cliente HTTP para injeção.

### Standalone e NgModule

Em projetos modernos, componentes **standalone** são a opção recomendada e podem importar diretamente os componentes, diretivas e pipes usados em seu template. A forma tradicional com `NgModule` continua suportada e é comum em sistemas existentes; não é correto afirmar que deixou de funcionar. Na leitura de um projeto com módulos, procure `declarations`, `imports`, `exports` e `providers`. A migração pode ser gradual.

## 3. Componentes e templates

Um componente representa uma parte da interface e normalmente reúne classe TypeScript, template HTML e estilos.

```ts
import { Component } from '@angular/core';

@Component({
  selector: 'app-boas-vindas',
  standalone: true,
  template: `
    <h2>Olá, {{ nome }}!</h2>
    <button type="button" (click)="alterarNome()">Alterar nome</button>
  `,
})
export class BoasVindasComponent {
  nome = 'Guilherme';

  alterarNome(): void {
    this.nome = 'Ana';
  }
}
```

Para usá-lo no template de um componente standalone, importe `BoasVindasComponent` no array `imports` do componente que o contém e escreva `<app-boas-vindas />`.

### Tipos de data binding

| Sintaxe | Direção e uso | Exemplo |
| --- | --- | --- |
| `{{ valor }}` | Classe → texto do template | `{{ nome }}` |
| `[propriedade]` | Expressão → propriedade de elemento ou input de componente | `[disabled]="carregando"` |
| `(evento)` | Evento → método ou expressão | `(click)="salvar()"` |
| `[(ngModel)]` | Valor e mudança de valor, em formulários por template | `[(ngModel)]="nome"` |
| `[class.ativa]` | Condição → classe CSS | `[class.ativa]="selecionada"` |
| `[attr.aria-label]` | Expressão → atributo HTML | `[attr.aria-label]="descricao"` |

`(evento)` também é usado para eventos nativos do DOM, não apenas para comunicação entre componentes. Para `ngModel`, importe `FormsModule` no componente ou módulo que o utiliza:

```ts
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-filtro-simples',
  standalone: true,
  imports: [FormsModule],
  template: `
    <label for="nome">Nome</label>
    <input id="nome" [(ngModel)]="nome" />
    <p>Você digitou: {{ nome }}</p>
  `,
})
export class FiltroSimplesComponent {
  nome = '';
}
```

### Componentes standalone e imports

`imports` contém **dependências usadas no template**. Por exemplo, para usar `RouterLink`, um componente filho ou `DatePipe`, importe-os ali. Serviços são disponibilizados por providers e normalmente acessados por injeção, não pelo `imports` do componente.

## 4. Comunicação entre componentes

### Pai → filho com `input`; filho → pai com `output`

```ts
// consulta-card.component.ts
import { Component, input, output } from '@angular/core';
import { Consulta } from './consulta.model';

@Component({
  selector: 'app-consulta-card',
  standalone: true,
  template: `
    <article>
      <h3>{{ consulta().animal }}</h3>
      <p>{{ consulta().data }}</p>
      <button type="button" (click)="selecionar.emit(consulta().id)">
        Ver detalhes
      </button>
    </article>
  `,
})
export class ConsultaCardComponent {
  readonly consulta = input.required<Consulta>();
  readonly selecionar = output<number>();
}
```

```ts
// exemplo do componente pai
import { Component } from '@angular/core';
import { ConsultaCardComponent } from './consulta-card.component';
import { Consulta } from './consulta.model';

@Component({
  selector: 'app-consultas',
  standalone: true,
  imports: [ConsultaCardComponent],
  template: `
    <app-consulta-card
      [consulta]="consulta"
      (selecionar)="abrirDetalhes($event)"
    />
  `,
})
export class ConsultasComponent {
  consulta: Consulta = { id: 1, animal: 'Mel', data: '2027-03-10' };

  abrirDetalhes(id: number): void {
    console.log('Consulta escolhida:', id);
  }
}
```

`input.required` declara um input obrigatório; por ser um signal de entrada, lê-se com `consulta()`. `output` emite um evento para o pai, acessível no template como `$event`. Projetos existentes também podem usar `@Input()` e `@Output()` com `EventEmitter`.

### Content projection: `<ng-content>`

Útil quando o pai deve decidir o conteúdo de um componente reutilizável:

```ts
import { Component } from '@angular/core';

@Component({
  selector: 'app-card',
  standalone: true,
  template: `
    <article class="card">
      <header><ng-content select="[card-titulo]" /></header>
      <section><ng-content /></section>
      <footer><ng-content select="[card-acoes]" /></footer>
    </article>
  `,
})
export class CardComponent {}
```

```html
<app-card>
  <h2 card-titulo>Consulta de Mel</h2>
  <p>Retorno agendado para março.</p>
  <button card-acoes type="button">Ver detalhes</button>
</app-card>
```

Os seletores escolhem os slots; o `<ng-content>` sem `select` recebe o conteúdo restante. O componente pai precisa importar `CardComponent`. Projeção não substitui uma solução completa de modal: foco, teclado e acessibilidade também precisam ser tratados.

## 5. Signals e estado reativo

Um **signal** armazena um valor atual e permite que o Angular acompanhe onde ele é lido. Use-o especialmente para estado de interface e valores derivados.

```ts
import { Component, computed, signal } from '@angular/core';

@Component({
  selector: 'app-contador',
  standalone: true,
  template: `
    <p>Quantidade: {{ quantidade() }}</p>
    <p>Dobro: {{ dobro() }}</p>
    <button type="button" (click)="incrementar()">Adicionar</button>
    <button type="button" (click)="zerar()">Zerar</button>
  `,
})
export class ContadorComponent {
  readonly quantidade = signal(0);
  readonly dobro = computed(() => this.quantidade() * 2);

  incrementar(): void {
    this.quantidade.update((valor) => valor + 1);
  }

  zerar(): void {
    this.quantidade.set(0);
  }
}
```

- `signal(valorInicial)`: cria estado gravável; `quantidade()` lê o valor.
- `.set(valor)`: substitui o valor; `.update(fn)` calcula um novo valor a partir do anterior.
- `computed(fn)`: deriva um valor de outros signals. É calculado de forma preguiçosa e tem seu resultado armazenado até as dependências mudarem.
- `effect(fn)`: executa uma reação a leituras de signals. Prefira `computed` para dados derivados; reserve `effect` para integrar estado com efeitos externos, como uma biblioteca de gráficos.

Para coleções, atualize com uma nova referência:

```ts
readonly animais = signal<string[]>(['Mel']);

adicionarAnimal(nome: string): void {
  this.animais.update((atuais) => [...atuais, nome]);
}
```

Evite `this.animais().push(nome)`: alterar o array diretamente pode não notificar os consumidores. `readonly` impede a substituição da propriedade, mas não torna o conteúdo profundamente imutável.

### Efeitos com cuidado

```ts
import { Component, effect, signal } from '@angular/core';

@Component({
  selector: 'app-exemplo-effect',
  standalone: true,
  template: `<button type="button" (click)="tema.set('escuro')">Tema escuro</button>`,
})
export class ExemploEffectComponent {
  readonly tema = signal('claro');

  constructor() {
    effect(() => {
      console.log('Tema atualizado:', this.tema());
    });
  }
}
```

Não dependa da ordem exata de execução de efeitos como se fossem chamadas síncronas comuns. Dependendo do contexto em que são criados, eles são agendados de modo diferente. Evite usar um effect para copiar um signal em outro quando um `computed` resolve o problema.

### Signals e Zone.js

Signals são um mecanismo de estado e também uma das formas de notificar o Angular sobre mudanças. Eles **não são a mesma coisa** que o mecanismo de detecção de mudanças. É possível usar Signals em projetos com Zone.js ou sem ele. Conforme a documentação oficial, Angular 21+ usa configuração zoneless por padrão, embora projetos existentes possam continuar usando Zone.js. Em Angular 20, a configuração zoneless pode ser habilitada explicitamente em versões compatíveis. Verifique a configuração efetiva do projeto antes de alterá-la.

## 6. RxJS e Observables

Um `Observable<T>` representa uma fonte que pode emitir zero, um ou vários valores, concluir ou falhar. O Angular usa Observables, por exemplo, em `HttpClient`, eventos do roteador e mudanças de formulários.

| Conceito | Signal | Observable |
| --- | --- | --- |
| Objetivo comum | Valor atual e estado derivado | Sequência de eventos ou dados ao longo do tempo |
| Leitura | `valor()` | Assinatura, `async` pipe ou conversão |
| Valor inicial | Um signal comum começa com valor | Uma fonte pode ainda não ter emitido |
| Ferramentas | `computed`, `effect` | Operadores como `map`, `switchMap`, `catchError` |
| HTTP | Pode armazenar ou expor resultado | `HttpClient` retorna Observable por padrão |

Não é necessário escolher apenas um modelo: use Observables para compor fluxos e Signals para expor estado ao template quando fizer sentido.

### `pipe`, `map` e `catchError`

```ts
import { catchError, map, of } from 'rxjs';

// Este trecho pressupõe um HttpClient já injetado em `this.http`.
const nomes$ = this.http.get<Consulta[]>('/api/consultas').pipe(
  map((consultas) => consultas.map((consulta) => consulta.animal)),
  catchError((erro: unknown) => {
    console.error('Falha ao carregar consultas', erro);
    return of<string[]>([]);
  }),
);
```

`pipe` encadeia operadores. `map` transforma as emissões. `catchError` trata falhas e retorna outro Observable. Uma lista vazia como fallback pode esconder o erro do usuário: para telas reais, mantenha também um estado de erro visível.

### Observables são frequentemente lazy

Um Observable de `HttpClient` normalmente inicia a requisição **ao ser assinado**. Assiná-lo duas vezes normalmente cria duas requisições. A resposta costuma completar o Observable; ainda assim, cancelar uma assinatura quando a tela é destruída pode evitar respostas tardias. Interceptors podem alterar esse comportamento.

```ts
this.http.get<Consulta[]>('/api/consultas').subscribe({
  next: (consultas) => console.log(consultas),
  error: (erro: unknown) => console.error(erro),
});
```

Em templates, o `AsyncPipe` faz e limpa a assinatura automaticamente. Em código imperativo, `takeUntilDestroyed` é útil, principalmente para fontes de longa duração.

```ts
import { Component, DestroyRef, inject } from '@angular/core';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

@Component({ selector: 'app-observar-rotas', standalone: true, template: '' })
export class ObservarRotasComponent {
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  iniciarObservacao(): void {
    this.router.events.pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((evento) => console.log(evento));
  }
}
```

Passamos `DestroyRef` explicitamente porque o método pode ser chamado fora de um contexto de injeção. Não crie assinaturas repetidas sem necessidade a cada clique.

### `switchMap` e cancelamento

`switchMap` troca a assinatura interna pela mais recente. Em busca por texto, uma resposta antiga deixa de atualizar a interface quando chega uma busca nova; em `HttpClient`, cancelar a assinatura geralmente aborta a requisição em andamento no cliente. O servidor pode já ter processado o pedido, portanto cancelamento não garante desfazer uma alteração.

| Operador | Comportamento | Uso comum |
| --- | --- | --- |
| `switchMap` | Troca para o Observable mais recente | Busca/autocomplete |
| `concatMap` | Processa em sequência | Operações que precisam preservar ordem |
| `mergeMap` | Permite execuções simultâneas | Tarefas independentes |
| `exhaustMap` | Ignora novas emissões enquanto uma operação está ativa | Evitar envio repetido durante um salvamento |

A escolha depende da regra de negócio. Não use `switchMap` automaticamente para escritas que não podem ser descartadas.

## 7. Signals e RxJS juntos

### De Observable para Signal: `toSignal`

```ts
import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ConsultaService } from './consulta.service';

@Component({
  selector: 'app-lista-consultas',
  standalone: true,
  template: `
    @for (consulta of consultas(); track consulta.id) {
      <p>{{ consulta.animal }}</p>
    } @empty {
      <p>Nenhuma consulta encontrada.</p>
    }
  `,
})
export class ListaConsultasComponent {
  private readonly service = inject(ConsultaService);
  readonly consultas = toSignal(this.service.listar(), { initialValue: [] });
}
```

`toSignal` assina a fonte imediatamente e, por padrão, encerra a assinatura quando seu contexto é destruído. Crie a conversão uma vez e reutilize o signal. Se a fonte falhar sem tratamento, a leitura do signal propagará o erro. A lista vazia inicial deste exemplo não diferencia carregamento de lista vazia: uma tela real deve modelar carregamento e erro separadamente.

### De Signal para Observable: `toObservable`

A seguir, uma busca por nome que limita requisições, descarta resultados antigos e mantém o fluxo vivo após erro:

```ts
import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, debounceTime, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { Consulta } from './consulta.model';

type ResultadoBusca = { dados: Consulta[]; erro: string | null };

@Component({
  selector: 'app-busca-consultas',
  standalone: true,
  template: `
    <label for="busca">Buscar animal</label>
    <input id="busca" #campo (input)="termo.set(campo.value)" />
    @if (resultado().erro; as erro) { <p role="alert">{{ erro }}</p> }
    @for (consulta of resultado().dados; track consulta.id) {
      <p>{{ consulta.animal }}</p>
    }
  `,
})
export class BuscaConsultasComponent {
  private readonly http = inject(HttpClient);
  readonly termo = signal('');
  private readonly termo$ = toObservable(this.termo);

  readonly resultado = toSignal(
    this.termo$.pipe(
      map((texto) => texto.trim()),
      debounceTime(300),
      distinctUntilChanged(),
      switchMap((texto) => {
        if (!texto) return of<ResultadoBusca>({ dados: [], erro: null });
        return this.http.get<Consulta[]>('/api/consultas', { params: { animal: texto } }).pipe(
          map((dados): ResultadoBusca => ({ dados, erro: null })),
          catchError(() => of<ResultadoBusca>({ dados: [], erro: 'Não foi possível buscar.' })),
        );
      }),
    ),
    { initialValue: { dados: [], erro: null } as ResultadoBusca },
  );
}
```

O endpoint e o filtro `animal` são apenas exemplos. O `catchError` fica dentro do `switchMap` para que uma falha em uma busca não finalize todo o fluxo de buscas. A conversão normalmente requer contexto de injeção, como a inicialização de propriedades de um componente; fora dele é preciso fornecer um `Injector` conforme a API.

## 8. Injeção de dependência

Injeção de dependência (DI) significa que uma classe recebe dependências de um contêiner, em vez de criá-las manualmente com `new`. Isso facilita reutilização, troca de implementações e testes.

```ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Consulta } from './consulta.model';

@Injectable({ providedIn: 'root' })
export class ConsultaService {
  private readonly http = inject(HttpClient);

  listar(): Observable<Consulta[]> {
    return this.http.get<Consulta[]>('/api/consultas');
  }
}
```

Em geral, `providedIn: 'root'` cria uma instância compartilhada no injector raiz **daquela aplicação**, quando necessária. Não significa singleton global entre abas ou entre aplicações Angular distintas. Um provider mais próximo pode substituir esse serviço para uma parte da árvore.

### Escopo por componente

```ts
import { Component, Injectable, inject, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class FiltroService {
  readonly termo = signal('');
}

@Component({
  selector: 'app-painel-filtro',
  standalone: true,
  providers: [FiltroService],
  template: `
    <button type="button" (click)="filtro.termo.set('Mel')">Filtrar por Mel</button>
    <p>{{ filtro.termo() }}</p>
  `,
})
export class PainelFiltroComponent {
  readonly filtro = inject(FiltroService);
}
```

Cada instância de `app-painel-filtro` recebe um provider próprio; seus descendentes podem compartilhá-lo, salvo se outro provider mais próximo o substituir. Sem o provider no componente, a injeção usa a instância apropriada da hierarquia, como a do root. Também existem providers no nível de rotas e de outros injectors.

`inject()` deve ser chamado em um contexto de injeção, como inicializador de propriedade ou construtor de classe criada pelo Angular, factory ou função de guard. Usá-lo arbitrariamente dentro de um método chamado depois pode falhar. Injeção pelo construtor também continua válida.

## 9. Ciclo de vida

| Momento/API | Quando usar |
| --- | --- |
| `constructor` | Inicialização simples e dependências; inputs ainda não são o lugar seguro para lógica de inicialização |
| `ngOnChanges` | Reagir a mudanças de inputs tradicionais, inclusive antes do primeiro `ngOnInit` |
| `ngOnInit` | Inicializar lógica após a primeira configuração dos inputs |
| `ngAfterViewInit` | Agir após inicialização da view e suas consultas |
| `afterNextRender` | Agendar trabalho depois que o Angular renderizar; útil para integração com DOM |
| `ngOnDestroy` / `DestroyRef` | Limpar timers, listeners e recursos associados à instância |

```ts
import { Component, DestroyRef, afterNextRender, inject } from '@angular/core';

@Component({ selector: 'app-relogio', standalone: true, template: `<p>Relógio ativo</p>` })
export class RelogioComponent {
  private readonly destroyRef = inject(DestroyRef);

  constructor() {
    const timer = setInterval(() => console.log('tick'), 1000);
    this.destroyRef.onDestroy(() => clearInterval(timer));

    afterNextRender(() => {
      console.log('Renderização concluída no navegador');
      // Ex.: integrar uma biblioteca que precisa medir um elemento.
    });
  }
}
```

`afterNextRender` é uma função de callback de renderização, não um método `ngAfter...` da classe. Ela precisa ser registrada em um contexto de injeção e não é executada durante renderização no servidor. Manipulação direta do DOM requer cuidado com SSR, hidratação e segurança. Use bindings do Angular sempre que possível; quando precisar medir e escrever no DOM, consulte as fases de renderização da API.

## 10. Controle de fluxo e diretivas

### `@if`, `@for`, `@empty` e `@switch`

```html
@if (carregando()) {
  <p>Carregando consultas...</p>
} @else if (erro()) {
  <p role="alert">{{ erro() }}</p>
} @else {
  @for (consulta of consultas(); track consulta.id) {
    <article>
      <h3>{{ consulta.animal }}</h3>
      @switch (consulta.status) {
        @case ('AGENDADA') { <span>Agendada</span> }
        @case ('CONCLUIDA') { <span>Concluída</span> }
        @default { <span>Outro status</span> }
      }
    </article>
  } @empty {
    <p>Nenhuma consulta encontrada.</p>
  }
}
```

Exemplo ilustrativo: o modelo precisaria ter uma propriedade `status`. `track consulta.id` permite ao Angular associar itens aos elementos existentes. Prefira uma chave estável e única; índice só costuma ser adequado para listas estáticas. Projetos antigos ainda usam `*ngIf`, `*ngFor` e `*ngSwitch` com os respectivos imports; elas continuam relevantes na manutenção.

### `@defer`: carregamento adiado

```html
@defer (on viewport) {
  <app-grafico-consultas />
} @placeholder {
  <div>O gráfico será carregado quando estiver próximo.</div>
} @loading (after 200ms; minimum 500ms) {
  <p>Carregando gráfico...</p>
} @error {
  <p>Não foi possível carregar o gráfico.</p>
}
```

`on viewport` é um gatilho; existem outros, como `on interaction`. O componente do gráfico deve ser importado no componente que declara o template. Para que uma dependência seja efetivamente carregada separadamente, ela precisa atender às condições de defer da versão Angular, incluindo ser standalone e não ser referenciada fora do bloco no mesmo arquivo. Imports e bundler também influenciam o resultado. O placeholder deve ter um único elemento raiz para esse gatilho implícito. Confira o bundle de produção antes de presumir redução no carregamento inicial.

### Diretiva de atributo

Uma diretiva pode acrescentar comportamento a um elemento existente. Exemplo simples de destaque ao receber foco:

```ts
import { Directive, HostBinding, HostListener } from '@angular/core';

@Directive({ selector: '[appDestaqueFoco]', standalone: true })
export class DestaqueFocoDirective {
  @HostBinding('class.com-foco') temFoco = false;

  @HostListener('focus') aoFocar(): void { this.temFoco = true; }
  @HostListener('blur') aoDesfocar(): void { this.temFoco = false; }
}
```

```html
<label for="animal">Animal</label>
<input id="animal" appDestaqueFoco />
```

O componente que usa a diretiva deve importá-la e definir o estilo `.com-foco` no escopo adequado. Diretivas estruturais, como as tradicionais `*ngIf` e `*ngFor`, controlam views; diretivas de atributo alteram comportamento ou aparência de elementos. Para máscaras de CPF, considere posição do cursor, colagem, acessibilidade e integração com formulários: uma máscara visual não valida o CPF.

## 11. Pipes

Pipes transformam valores para exibição no template. `DatePipe`, `CurrencyPipe` e `AsyncPipe` precisam ser importados em componentes standalone.

```ts
import { Component } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';

@Component({
  selector: 'app-resumo-pagamento',
  standalone: true,
  imports: [CurrencyPipe, DatePipe],
  template: `
    <p>Data: {{ data | date:'dd/MM/yyyy' }}</p>
    <p>Valor: {{ valor | currency:'BRL' }}</p>
  `,
})
export class ResumoPagamentoComponent {
  data = new Date(2027, 2, 10);
  valor = 150;
}
```

O idioma, a formatação e o fuso horário dependem da configuração de locale e da entrada. Para formatação brasileira, registre os dados de `pt-BR` e configure `LOCALE_ID`. Cuidado com datas sem horário ou fuso recebidas da API: defina uma convenção entre frontend e backend para evitar mudança inesperada de dia.

Exemplo de Observable no template:

```html
@if (consultas$ | async; as consultas) {
  <p>Total: {{ consultas.length }}</p>
}
```

Aqui `consultas$` é um Observable declarado na classe e o componente precisa importar `AsyncPipe`.

## 12. Formulários reativos

Reactive Forms modela controles, estados e validações em TypeScript. Importe `ReactiveFormsModule` no componente. Um controle pode estar `valid`, `invalid`, `pending`, `touched`, `dirty` ou `disabled`.

```ts
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

@Component({
  selector: 'app-consulta-form',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <form [formGroup]="form" (ngSubmit)="salvar()">
      <label for="animal">Nome do animal</label>
      <input id="animal" formControlName="animal" />
      @if (form.controls.animal.touched && form.controls.animal.hasError('required')) {
        <p role="alert">Informe o nome do animal.</p>
      }

      <label for="data">Data</label>
      <input id="data" type="date" formControlName="data" />
      @if (form.controls.data.touched && form.controls.data.invalid) {
        <p role="alert">Informe a data.</p>
      }

      <label for="observacoes">Observações</label>
      <textarea id="observacoes" formControlName="observacoes"></textarea>
      <button type="submit" [disabled]="form.pending">Salvar</button>
    </form>
  `,
})
export class ConsultaFormComponent {
  private readonly fb = inject(FormBuilder).nonNullable;
  readonly form = this.fb.group({
    animal: ['', [Validators.required, Validators.maxLength(100)]],
    data: ['', Validators.required],
    observacoes: [''],
  });

  salvar(): void {
    if (this.form.invalid || this.form.pending) {
      this.form.markAllAsTouched();
      return;
    }
    const dados = this.form.getRawValue();
    console.log('Enviar à API:', dados);
  }
}
```

`nonNullable` torna os valores desse formulário não nulos e altera o comportamento de reset para usar o valor inicial. `value` pode excluir controles desabilitados; `getRawValue()` os inclui. Desabilitar o botão apenas durante `pending` permite que o usuário envie e veja os erros. Em aplicações reais, inclua estado de envio para evitar pedidos duplicados.

### Validador síncrono personalizado

```ts
import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export function nomeNaoPodeSerAdmin(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const valor = String(control.value ?? '').trim().toLowerCase();
    return valor === 'admin' ? { nomeReservado: true } : null;
  };
}
```

Use no array de validadores: `['', [Validators.required, nomeNaoPodeSerAdmin()]]`. No template, verifique `form.controls.animal.hasError('nomeReservado')`.

### Validador assíncrono

Exemplo didático: um endpoint informa se um e-mail está em uso. Retorne um Observable finito com `null` se válido ou um objeto de erro caso contrário.

```ts
import { HttpClient } from '@angular/common/http';
import { AsyncValidatorFn } from '@angular/forms';
import { catchError, map, of, take } from 'rxjs';

export function emailDisponivelValidator(http: HttpClient): AsyncValidatorFn {
  return (control) => {
    const email = String(control.value ?? '').trim();
    if (!email) return of(null); // Validators.required trata campo vazio

    return http.get<{ disponivel: boolean }>('/api/emails/disponibilidade', {
      params: { email },
    }).pipe(
      map((resultado) => resultado.disponivel ? null : { emailEmUso: true }),
      // Decisão de produto: bloquear o envio se não foi possível verificar.
      catchError(() => of({ verificacaoIndisponivel: true })),
      take(1),
    );
  };
}
```

```ts
// Em uma classe com `http` injetado:
readonly email = new FormControl('', {
  nonNullable: true,
  validators: [Validators.required, Validators.email],
  asyncValidators: [emailDisponivelValidator(this.http)],
  updateOn: 'blur',
});
```

Importe `FormControl` e `Validators` de `@angular/forms` e injete `HttpClient` na classe. `updateOn: 'blur'` reduz chamadas; também é possível adotar debounce conforme o fluxo. Mostre erro de indisponibilidade ao usuário. O backend ainda deve validar unicidade na gravação, pois o valor pode mudar entre a consulta e o envio. Verificar existência de e-mails pode permitir enumeração de contas: decida o comportamento com o backend.

`form.valueChanges` é um Observable e permite reagir a alterações. Use `AsyncPipe`, `toSignal` ou gerencie a assinatura segundo o ciclo de vida.

## 13. HTTP e integração com API

Configure `provideHttpClient()` no bootstrap ou em `app.config.ts`. O serviço abaixo é um contrato ilustrativo: confira URLs, paginação, formatos e códigos reais do seu backend.

```ts
// consulta.model.ts
export interface Consulta {
  id: number;
  animal: string;
  data: string;
  observacoes?: string;
}
export type CriarConsulta = Omit<Consulta, 'id'>;
```

```ts
// consulta.service.ts
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Consulta, CriarConsulta } from './consulta.model';

@Injectable({ providedIn: 'root' })
export class ConsultaService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/consultas';

  listar(): Observable<Consulta[]> { return this.http.get<Consulta[]>(this.url); }
  buscar(id: number): Observable<Consulta> { return this.http.get<Consulta>(`${this.url}/${id}`); }
  criar(dados: CriarConsulta): Observable<Consulta> { return this.http.post<Consulta>(this.url, dados); }
  atualizar(id: number, dados: CriarConsulta): Observable<Consulta> {
    return this.http.put<Consulta>(`${this.url}/${id}`, dados);
  }
  excluir(id: number): Observable<void> { return this.http.delete<void>(`${this.url}/${id}`); }
}
```

`get<Consulta[]>()` informa ao TypeScript o formato esperado, mas não garante que a resposta real respeita esse formato. Uma API pode retornar paginação em vez de uma lista simples, e `PUT` ou `DELETE` podem responder com `204 No Content`. Adapte os tipos e o contrato.

### Carregamento, erro e sucesso

```ts
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { Consulta } from './consulta.model';
import { ConsultaService } from './consulta.service';

@Component({
  selector: 'app-listagem',
  standalone: true,
  template: `
    @if (carregando()) { <p>Carregando...</p> }
    @else if (erro()) { <p role="alert">{{ erro() }}</p> }
    @else {
      @for (consulta of consultas(); track consulta.id) {
        <p>{{ consulta.animal }}</p>
      } @empty { <p>Nenhuma consulta.</p> }
    }
  `,
})
export class ListagemComponent {
  private readonly service = inject(ConsultaService);
  readonly consultas = signal<Consulta[]>([]);
  readonly carregando = signal(true);
  readonly erro = signal<string | null>(null);

  constructor() {
    this.service.listar().pipe(
      takeUntilDestroyed(),
      finalize(() => this.carregando.set(false)),
    ).subscribe({
      next: (dados) => this.consultas.set(dados),
      error: () => this.erro.set('Não foi possível carregar as consultas.'),
    });
  }
}
```

`finalize` roda na conclusão, no erro e no cancelamento. Neste exemplo há apenas uma requisição inicial; se houver recarregamentos concorrentes, modele o estado de carregamento para cada requisição e escolha uma estratégia de cancelamento.

### CORS e ambiente

Se o Angular acessar um domínio ou porta diferente, o navegador pode exigir CORS. Configure origens e métodos permitidos no backend, não apenas no Angular. Em desenvolvimento é possível configurar um proxy. Uma URL pública de API pode ser configurada por ambiente, mas arquivos gerados para o navegador não são lugar para guardar senhas ou chaves secretas.

## 14. Rotas, guards e resolvers

### Rotas e carregamento sob demanda

```ts
// app.routes.ts
import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'consultas' },
  {
    path: 'consultas',
    loadComponent: () => import('./features/consultas/lista.component')
      .then((m) => m.ListaComponent),
  },
  {
    path: 'consultas/:id',
    loadComponent: () => import('./features/consultas/detalhe.component')
      .then((m) => m.DetalheComponent),
  },
  { path: '**', redirectTo: 'consultas' },
];
```

`loadComponent` permite dividir o carregamento por rota. `:id` é um parâmetro; `**` trata caminhos desconhecidos. Os arquivos e componentes do exemplo devem existir.

```ts
// componente raiz, com RouterOutlet e RouterLink importados
import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterOutlet],
  template: `
    <nav><a routerLink="/consultas">Consultas</a></nav>
    <router-outlet />
  `,
})
export class AppComponent {}
```

Para navegar programaticamente: `inject(Router).navigate(['/consultas', id])`. Leia parâmetros por `ActivatedRoute.paramMap` quando puderem mudar enquanto o componente permanece ativo; `snapshot` é uma fotografia pontual.

### Guard de autenticação

```ts
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const autenticacaoGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.estaAutenticado()
    ? true
    : router.createUrlTree(['/login'], { queryParams: { retorno: state.url } });
};
```

```ts
// Em uma rota:
{ path: 'consultas', canActivate: [autenticacaoGuard], loadComponent: /* ... */ }
```

O serviço de autenticação é uma abstração do projeto. O exemplo de configuração é um trecho ilustrativo: substitua o comentário por uma função de carregamento válida. O guard melhora a navegação, mas **não protege dados ou endpoints**: o backend deve validar identidade e permissões em toda operação. O estado de login pode precisar ser restaurado de forma assíncrona antes da decisão.

### `canDeactivate`: alterações não salvas

```ts
import { CanDeactivateFn } from '@angular/router';

export interface PodeSair {
  podeSair(): boolean;
}

export const alteracoesPendentesGuard: CanDeactivateFn<PodeSair> = (componente) =>
  componente.podeSair();
```

```ts
// No componente de edição que implementa PodeSair:
podeSair(): boolean {
  return !this.form.dirty || window.confirm('Descartar alterações não salvas?');
}
```

Associe `canDeactivate: [alteracoesPendentesGuard]` à rota da tela. `window.confirm` serve para um exemplo no navegador; considere SSR, acessibilidade e políticas do produto. Esse guard cuida da navegação Angular e não cobre todos os fechamentos ou recarregamentos da aba. Depois de salvar com sucesso, marque o formulário como pristine quando apropriado.

### Resolver

```ts
import { inject } from '@angular/core';
import { ResolveFn } from '@angular/router';
import { Consulta } from './consulta.model';
import { ConsultaService } from './consulta.service';

export const consultaResolver: ResolveFn<Consulta> = (route) => {
  const id = Number(route.paramMap.get('id'));
  return inject(ConsultaService).buscar(id);
};
```

Na rota: `resolve: { consulta: consultaResolver }`. No componente, leia `ActivatedRoute.data` ou configure o binding dos dados da rota para inputs. O roteador espera o resolver antes de ativar a rota; isso é útil para dados essenciais, mas aumenta o tempo de navegação. Trate ID inválido e falha de rede com uma estratégia de navegação/erro, por exemplo no resolver ou via tratamento centralizado do roteador. Nem todo dado precisa bloquear a entrada na tela.

## 15. Interceptors

Interceptors funcionais inspecionam requisições e respostas do `HttpClient`. Uma requisição é imutável; para alterá-la, crie um clone. Não envie tokens para qualquer domínio indiscriminadamente.

```ts
import { HttpInterceptorFn, provideHttpClient, withInterceptors } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).accessToken();
  // Neste exemplo, somente URLs relativas do próprio backend começam com /api/.
  const eDaApi = req.url.startsWith('/api/');
  if (!token || !eDaApi) return next(req);

  return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};

// No app.config.ts, dentro de providers:
// provideHttpClient(withInterceptors([authInterceptor]))
```

Se a API tiver uma URL absoluta, valide origem e prefixo de caminho usando uma configuração confiável e `URL`, em vez de confiar em `startsWith` sobre um domínio textual. Evite adicionar token em endpoints de terceiros. O exemplo pressupõe um serviço que oferece `accessToken()`; o armazenamento e a renovação dependem da arquitetura de autenticação adotada.

Um interceptor de erro pode observar status, mas evite tratar todo `401` com logout automático sem considerar o fluxo de refresh. Para renovação com múltiplos pedidos simultâneos, modele uma única renovação compartilhada, evite loops e trate falhas explicitamente. Erros específicos da tela também precisam de tratamento local.

## 16. Estado da aplicação e NgRx

Estado é a informação que determina o que a aplicação mostra e permite fazer. Ele pode existir em escopos diferentes:

| Tipo | Exemplo | Solução inicial |
| --- | --- | --- |
| Local | Modal aberto; filtro de uma tela | Signal no componente |
| Compartilhado em parte da árvore | Filtro de vários componentes de uma tela | Serviço com signal, provider por rota/componente |
| Global | Usuário autenticado ou preferências compartilhadas | Serviço no root; solução de store se a complexidade justificar |
| Remoto | Lista de consultas da API | Serviço HTTP, estados de carregamento/erro e estratégia de atualização |
| URL | Página, filtro compartilhável | Parâmetros de rota e query params |

### Serviço como store simples

```ts
import { Injectable, computed, signal } from '@angular/core';
import { Consulta } from './consulta.model';

@Injectable({ providedIn: 'root' })
export class ConsultasStore {
  private readonly _consultas = signal<Consulta[]>([]);
  readonly consultas = this._consultas.asReadonly();
  readonly total = computed(() => this._consultas().length);

  substituir(consultas: Consulta[]): void {
    this._consultas.set(consultas);
  }

  adicionar(consulta: Consulta): void {
    this._consultas.update((atuais) => [...atuais, consulta]);
  }
}
```

`asReadonly()` impede que consumidores chamem `set` diretamente, mas não congela os objetos internos. Após salvar na API, atualize o estado com o retorno do servidor ou recarregue os dados; defina uma fonte de verdade e considere paginação e concorrência.

### Quando usar NgRx?

NgRx é uma família de bibliotecas para gerenciamento de estado e reatividade. No padrão clássico, **actions** descrevem eventos, **reducers** produzem o novo estado, **selectors** selecionam dados e **effects** coordenam efeitos assíncronos, como chamadas HTTP. Há também abordagens baseadas em Signals no ecossistema NgRx. Não é parte obrigatória do núcleo do Angular.

Um store pode ajudar quando várias telas compartilham estado complexo, existem fluxos assíncronos interdependentes ou previsibilidade e ferramentas de depuração compensam a estrutura adicional. Para uma tela simples, um serviço ou signal local costuma bastar.

**Em um projeto que já usa NgRx:** altere actions/reducers/selectors/effects quando a mudança realmente afeta o estado ou o fluxo centralizado. Não é obrigatório alterar a store para cada campo visual temporário. Antes de adicionar uma chamada HTTP direta ao componente, entenda as convenções do projeto para não criar duas fontes de verdade.

## 17. Detecção de mudanças e desempenho

Angular mantém o DOM sincronizado com o estado. Em `OnPush`, o Angular consegue evitar verificações desnecessárias em partes da árvore em situações suportadas, sem significar que o componente só atualiza ao receber novos inputs. Eventos, sinais lidos no template, `AsyncPipe`, inputs e outras notificações também participam.

```ts
import { ChangeDetectionStrategy, Component, signal } from '@angular/core';

@Component({
  selector: 'app-total',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<button type="button" (click)="total.update(somarUm)">{{ total() }}</button>`,
})
export class TotalComponent {
  readonly total = signal(0);
  readonly somarUm = (valor: number): number => valor + 1;
}
```

Padrões de change detection podem variar entre versões; explicitar `OnPush` torna a intenção clara. Ao atualizar objetos e listas, prefira novas referências quando necessário para que consumidores percebam a mudança. Use `track` em listas, lazy loading quando trouxer benefício, e meça antes de otimizar. Evite executar cálculos pesados repetidamente no template; `computed` pode ser adequado para estado derivado.

## 18. Testes

Teste comportamentos que importam: validação, interação, transformação de dados e tratamento de erro. O executor de testes e os arquivos gerados dependem da versão e das opções do projeto. `npm test` executa o script definido em `package.json`.

Exemplo de teste unitário sem depender de DOM para o validador:

```ts
import { FormControl } from '@angular/forms';
import { nomeNaoPodeSerAdmin } from './nome-nao-pode-ser-admin';

describe('nomeNaoPodeSerAdmin', () => {
  it('rejeita nome reservado ignorando espaços e caixa', () => {
    const validar = nomeNaoPodeSerAdmin();
    expect(validar(new FormControl(' Admin '))).toEqual({ nomeReservado: true });
  });

  it('aceita outro nome', () => {
    const validar = nomeNaoPodeSerAdmin();
    expect(validar(new FormControl('Mel'))).toBeNull();
  });
});
```

Para componentes, `TestBed` cria um ambiente de teste Angular. Para serviços HTTP, use `provideHttpClientTesting()` e `HttpTestingController`, confira URL, método e respostas de sucesso e falha sem chamar uma API real. Em testes de integração, verifique também o contrato com o backend. E2E valida jornadas completas no navegador.

## 19. Segurança e acessibilidade

- **Autorização:** guards e elementos escondidos são apenas experiência de interface; verifique acesso no servidor.
- **Dados sensíveis:** não coloque segredos em arquivos do frontend, repositórios ou variáveis que serão incluídas no bundle.
- **XSS:** use interpolação e bindings normais; evite inserir HTML arbitrário e chamadas que removem proteções de sanitização sem uma avaliação cuidadosa.
- **Tokens:** escolha armazenamento e renovação considerando o modelo de ameaças. `localStorage` é acessível ao JavaScript da página; cookies exigem atenção a atributos de segurança, CORS e CSRF quando aplicável.
- **Inputs:** associe `<label>` e `id`; apresente mensagens de erro compreensíveis e estados de carregamento.
- **Teclado:** use botões e links semânticos, garanta foco visível e operação sem mouse. Modais precisam gerenciar foco e retorno de foco.
- **Confiabilidade:** não dependa apenas de cor, máscara ou validação no navegador. O servidor continua responsável pela validação e integridade dos dados.

## 20. Organização de projeto

Não há uma única estrutura obrigatória. Uma organização por funcionalidade costuma facilitar manutenção:

```text
src/app/
├── core/
│   ├── auth/              # Autenticação e autorização de interface
│   ├── http/              # Interceptors e configuração HTTP
│   └── layout/            # Estrutura principal
├── shared/
│   ├── components/        # Componentes realmente reutilizáveis
│   ├── directives/
│   └── pipes/
├── features/
│   └── consultas/
│       ├── pages/         # Telas ligadas às rotas
│       ├── components/    # Componentes específicos da funcionalidade
│       ├── consulta.model.ts
│       ├── consulta.service.ts
│       ├── consulta.routes.ts
│       └── consultas.store.ts  # Somente se necessário
├── app.config.ts
└── app.routes.ts
```

Evite criar abstrações genéricas antes de existir uma necessidade real. Uma página pode coordenar carregamento, navegação e estado; componentes menores podem receber dados e emitir eventos; serviços encapsulam acesso à API e lógica compartilhada. Regras críticas continuam no backend.

## 21. Erros frequentes e roteiro de estudo

### Erros frequentes

| Sintoma | Possível causa | Como investigar |
| --- | --- | --- |
| Componente ou diretiva não reconhecido | Falta de import no componente standalone | Confira `imports` e o seletor |
| `No provider for HttpClient` | Provider HTTP ausente | Configure `provideHttpClient()` |
| `inject() must be called from an injection context` | `inject()` usado em método comum | Injete no inicializador, construtor ou outro contexto válido |
| `ngModel` desconhecido | `FormsModule` ausente | Importe `FormsModule` |
| Nenhuma chamada HTTP acontece | Observable sem assinatura | Use `async`, `toSignal` ou `subscribe` |
| Duas chamadas iguais | Duas assinaturas de Observable HTTP | Compartilhe a fonte quando necessário ou mantenha uma assinatura |
| Lista não atualiza como esperado | Mutação de coleção ou falta de notificação | Confira o modelo de estado e atualizações imutáveis |
| Erro de CORS | Backend não permite a origem | Verifique configuração no servidor e requisição no navegador |
| Guard liberou acesso indevido | Confiança apenas na interface | Proteja o endpoint no backend |
| Navegação fica bloqueada | Resolver lento ou com erro | Inspecione requisição e trate falhas do roteador |
| Data mostra dia incorreto | Convenção de fuso/data inconsistente | Verifique string, timezone, backend e formatação |

### Sequência prática de estudo

1. **Base:** TypeScript, componentes, templates, imports, binding e eventos. Construa uma lista local de consultas.
2. **Componentização:** separe listagem, card e formulário; pratique `input`, `output` e projeção de conteúdo.
3. **Estado:** controle filtro e seleção com `signal` e valores derivados com `computed`.
4. **API:** conecte a lista ao seu backend FastAPI usando serviço e `HttpClient`; mostre carregamento, lista vazia e erro.
5. **Fluxos:** adicione busca com `debounceTime`, `switchMap`, `catchError` e `toSignal`.
6. **Formulários:** crie cadastro, edição, validação e mensagens acessíveis com Reactive Forms.
7. **Rotas:** adicione telas de lista, detalhes e edição, parâmetros e lazy loading.
8. **Segurança:** integre login, guard e interceptor conforme o contrato de autenticação; valide tudo no servidor.
9. **Qualidade:** escreva testes para validações e chamadas importantes; revise acessibilidade, organização e tratamento de erros.
10. **Estado compartilhado:** primeiro identifique o escopo necessário; depois avalie service, Signals ou NgRx conforme a complexidade.

### Checklist para uma tela CRUD

- [ ] O componente importa o que usa no template.
- [ ] A API e o contrato foram confirmados com o backend.
- [ ] Estados de carregamento, vazio, sucesso e erro são visíveis.
- [ ] Formulário tem labels, validação e feedback.
- [ ] As assinaturas longas têm ciclo de vida definido.
- [ ] Exclusão e alterações relevantes recebem confirmação adequada ao produto.
- [ ] Rotas e endpoints verificam autenticação e permissão no lugar correto.
- [ ] Tokens e dados sensíveis são tratados conforme a arquitetura de segurança.
- [ ] O usuário consegue operar a tela por teclado.
- [ ] Os comportamentos críticos foram testados.

## 22. Referências oficiais

- [Documentação principal do Angular](https://angular.dev/overview)
- [Compatibilidade entre Angular, Node.js e TypeScript](https://angular.dev/reference/versions)
- [Componentes](https://angular.dev/guide/components)
- [Signals](https://angular.dev/guide/signals)
- [Aplicações zoneless](https://angular.dev/guide/zoneless)
- [Integração de RxJS com Signals](https://angular.dev/ecosystem/rxjs-interop)
- [Injeção de dependência](https://angular.dev/guide/di)
- [Ciclo de vida de componentes](https://angular.dev/guide/components/lifecycle)
- [Controle de fluxo](https://angular.dev/guide/templates/control-flow)
- [Carregamento adiado com @defer](https://angular.dev/guide/templates/defer)
- [Formulários reativos](https://angular.dev/guide/forms/reactive-forms)
- [Requisições HTTP](https://angular.dev/guide/http/making-requests)
- [Interceptors](https://angular.dev/guide/http/interceptors)
- [Roteamento e guards](https://angular.dev/guide/routing/route-guards)
- [Resolvers](https://angular.dev/guide/routing/data-resolvers)
- [Testes no Angular](https://angular.dev/guide/testing)
- [NgRx](https://ngrx.io/)
- [RxJS](https://rxjs.dev/guide/overview)
