# Atividade de Caixa Branca — Cenário 3: Processamento de Pedidos

**Aluno:** João Vítor Vieira Skierzynski — **RA:** 250964 — UniFacens
**Disciplina:** Testes de Software · **Modalidade:** individual · **Data:** 27/11/2026

## Sumário
1. [Introdução e identificação do cenário](#1-introdução-e-identificação-do-cenário)
2. [Instruções de execução](#2-instruções-de-execução)
3. [Análise estática (Etapa 1)](#3-análise-estática-etapa-1)
4. [Grafos de fluxo de controle e convenções](#4-grafos-de-fluxo-de-controle-e-convenções)
5. [Cálculo de V(G) por método](#5-cálculo-de-vg-por-método)
6. [Caminhos básicos independentes](#6-caminhos-básicos-independentes)
7. [Matriz de casos de teste e resultados](#7-matriz-de-casos-de-teste-e-resultados)
8. [Correções implementadas e comparação antes/depois](#8-correções-implementadas-e-comparação-antesdepois)
9. [Limitações](#9-limitações)
10. [Conclusão e referências](#10-conclusão-e-referências)

---

## 1. Introdução e identificação do cenário

O cenário atribuído é o **3 — processamento de pedidos**: a classe `ProcessadorPedidos` (arquivo `original/ProcessadorPedidos.java`, 50 linhas) com dois métodos principais:

| Método | Linhas | Função |
|---|---|---|
| `calcularAcrescimo(String pagamento, double subtotal, int parcelas)` | L6–L23 | Acréscimo da forma de pagamento: PIX 0%; CREDITO 3% (1 parcela) ou 8% (> 1 parcela); qualquer outro texto: 0. |
| `processar(double[] precos, String pagamento, boolean vip, int parcelas)` | L25–L45 | Soma os preços não negativos, aplica 10% de desconto VIP se subtotal > 100, soma o acréscimo (chamando `calcularAcrescimo`), grava `ultimoTotal` e `aprovado`. |
| `getUltimoTotal()` | L47–L49 | Getter (sem grafo, conforme o enunciado). |

**Interação entre os métodos:** `processar` (nó 10, L36) chama `calcularAcrescimo` com o subtotal **já descontado**. Qualquer exceção do método chamado (por exemplo, `NullPointerException` do `switch` com `pagamento == null`) sobe para o `try/catch` de `processar` (L41–L43), que a ignora. Esse acoplamento é a origem dos defeitos mais graves e foi coberto por testes específicos (CT-17, CT-18 a CT-20, CT-23, FL-01).

Estrutura do repositório:

```
atividade-caixa-branca/
├── original/ProcessadorPedidos.java     # código-base, sem alterações
├── revisado/ProcessadorPedidos.java     # versão corrigida e comentada
├── testes/                              # JUnit 4 + runner + executar.sh + lib/
│   ├── original/OriginalCaminhosBasicosTest.java
│   ├── comum/FalhasLegadoTest.java      # roda nas duas versões
│   ├── revisado/RevisadoTest.java
│   ├── RelatorioRunner.java
│   ├── executar.sh
│   └── lib/ (junit-4.13.2.jar, hamcrest-core-1.3.jar)
├── diagramas/                           # .dot (fonte), .png e .svg dos dois grafos
├── evidencias/                          # saídas reais da execução dos testes
├── PLANO_DE_TESTE.xlsx                  # somente a aba CAIXA BRANCA (ESTÁTICO) preenchida
└── README.md
```

## 2. Instruções de execução

**Requisito:** JDK 11 ou superior (`javac` e `java` no PATH). JUnit e Hamcrest já estão em `testes/lib/`; nada precisa ser baixado.

**Linux / macOS / Git Bash (Windows):**

```bash
bash testes/executar.sh
```

O script compila e executa (1) o **original** com `OriginalCaminhosBasicosTest` + `FalhasLegadoTest` e (2) o **revisado** com `RevisadoTest` + `FalhasLegadoTest`, e grava as saídas em `evidencias/resultado_original.txt` e `evidencias/resultado_revisado.txt`. **No original, as falhas de `FalhasLegadoTest` são esperadas**: cada uma prova um defeito.

**Manualmente (também serve no Prompt de Comando do Windows; troque `:` por `;` no classpath):**

```bash
# versão corrigida + testes
mkdir -p build/revisado
javac -encoding UTF-8 -cp "testes/lib/junit-4.13.2.jar:testes/lib/hamcrest-core-1.3.jar" \
      -d build/revisado revisado/ProcessadorPedidos.java testes/RelatorioRunner.java \
      testes/revisado/*.java testes/comum/*.java
java -cp "build/revisado:testes/lib/junit-4.13.2.jar:testes/lib/hamcrest-core-1.3.jar" \
      RelatorioRunner RevisadoTest FalhasLegadoTest
```

Para refazer os diagramas (Graphviz): `dot -Tpng -Gdpi=130 diagramas/cfg_calcularAcrescimo.dot -o diagramas/cfg_calcularAcrescimo.png` e `neato -Tpng -Gdpi=130 diagramas/cfg_processar.dot -o diagramas/cfg_processar.png` (o segundo usa posições fixas para obter um desenho planar, por isso `neato`).

**O que foi realmente executado:** todos os testes das seções 7 e 8 foram executados com JDK 21 (`javac 21.0.13.1`) em 27/11/2026; as saídas completas estão em `evidencias/`. Não há banco de dados nem recurso externo neste cenário.

## 3. Análise estática (Etapa 1)

O registro completo (localização por método/linha, descrição, categoria, severidade com justificativa, risco e recomendação) está em **`PLANO_DE_TESTE.xlsx`, aba `CAIXA BRANCA (ESTÁTICO)`**. Convenção da coluna STATUS: **SIM = item atendido; NÃO = ocorrência encontrada.** Resumo:

| ID | Local | Ocorrência (trecho que sustenta) | Categoria | Severidade |
|---|---|---|---|---|
| 8 | `processar` L41–L43 | `catch (RuntimeException e) { }` vazio engole qualquer erro; o comentário "estado anterior é preservado" é enganoso | Tratamento de exceções | **Crítica** |
| 9 | `processar` L4, L39, L44 | `aprovado` é atributo e nunca volta a `false`: após um sucesso, todo pedido seguinte retorna `true` | Estado / falha lógica | **Alta** |
| 5 | `calcularAcrescimo` L8; `processar` L28 | `switch(null)` e `precos.length` com `null` lançam NPE sem tratamento útil | Validação de entrada | **Alta** |
| 10 | `processar` L29–L31 | `if (precos[i] >= 0)` descarta negativos e `NaN` em silêncio; `Infinity` é aceito | Validação de entrada | **Alta** |
| 11 | `calcularAcrescimo` L19–L20, L13 | `default` devolve 0 para "credito", "BOLETO", etc.; `parcelas <= 0` vira "à vista" | Validação / lógica | **Alta** |
| 12 | `processar` L37 | `total >= 0` é sempre verdadeiro (código morto); pedido vazio aprovado | Falha lógica / bordas | Média |
| 14 | L14, L16, L34; L41–L43 | `double` para dinheiro; erro sem log impede auditoria | Segurança / integridade | Média |
| 15 | L3–L4, L38–L39 | Dois campos de estado escritos sem sincronização | Concorrência | Média |
| 1 | classe e métodos | Nenhuma documentação (Javadoc) | Documentação | Média |
| 3 | L9, L12, L14, L16, L33, L34 | Literais "mágicos" (0.08, 0.03, 0.90, 100, "PIX", "CREDITO") | Nomenclatura / boas práticas | Baixa |
| 16 | `processar` | Muitas responsabilidades em um método (V(G) = 8) | Legibilidade | Baixa |
| 17 | L7, L10, L20 | `acrescimo = 0` atribuído três vezes | Redundância | Baixa |

Itens **sem ocorrência** (SIM): nomenclatura de classe/arquivo (ID 2), laços sem parada (ID 4: o único `for` termina), variáveis não inicializadas (ID 6), arquitetura (ID 7: sem camadas no cenário) e recursos externos (ID 13: não há arquivos nem conexões a fechar).

## 4. Grafos de fluxo de controle e convenções

Os grafos foram construídos **sobre o código original**. Fontes: `diagramas/cfg_calcularAcrescimo.dot` e `diagramas/cfg_processar.dot` (Graphviz).

**Convenções adotadas**

- Um nó por comando sequencial ou por decisão; comandos sequenciais consecutivos sem desvio formam um só nó (ex.: nó 12 = L38–L39).
- O `for` é decomposto em inicialização (nó 2), teste (nó 3) e atualização (nó 6, com aresta de volta ao teste). O término do laço é a aresta "F" do nó 3.
- `switch` é uma decisão de 3 saídas (PIX, CREDITO, default). Cada `break` e cada `return` é um nó próprio e entra na topologia: os `break` (nós 4 e 8) levam ao nó 10, que contém o `return`.
- `&&` com curto-circuito é modelado como **duas decisões** (nós 7 e 8). Se fosse contado como um único predicado, V(G) de `processar` cairia de 8 para 7.
- **Exceções modeladas** (arestas tracejadas vermelhas, só em `processar`, que tem `try/catch`): (a) `NullPointerException` em `precos.length` (nó 3 → nó 13); (b) `NullPointerException` lançada por `calcularAcrescimo` quando `pagamento == null`, ou qualquer outra `RuntimeException` do método chamado (nó 10 → nó 13). Não foram modeladas arestas para `OutOfMemoryError`/`StackOverflowError` (não são `RuntimeException`) nem para `precos[i]` (o índice é sempre válido dentro do laço).
- Em `calcularAcrescimo` não há `try/catch`; o NPE do `switch(null)` apenas sai do método e **não** foi desenhado. Desenhá-lo (um nó de saída excepcional e uma aresta) somaria 1 nó e 1 aresta e **não alteraria V(G)**.
- P = 1 em ambos (um componente conexo). Todos os nós alcançam o nó de saída.

### 4.1 `calcularAcrescimo` — N = 11, E = 13, P = 1, V(G) = 4

![CFG calcularAcrescimo](diagramas/cfg_calcularAcrescimo.png)

| Nó | Linha | Conteúdo | Nó | Linha | Conteúdo |
|---|---|---|---|---|---|
| 1 | L7 | `acrescimo = 0` (entrada) | 7 | L16 | `acrescimo = subtotal * 0.03` |
| 2 | L8 | `switch (pagamento)` | 8 | L18 | `break` |
| 3 | L10 | `case "PIX": acrescimo = 0` | 9 | L20 | `default: acrescimo = 0` |
| 4 | L11 | `break` | 10 | L22 | `return acrescimo` |
| 5 | L13 | `if (parcelas > 1)` | 11 | — | saída |
| 6 | L14 | `acrescimo = subtotal * 0.08` | | | |

**Arestas (13):** 1→2, 2→3 (PIX), 2→5 (CREDITO), 2→9 (default), 3→4, 4→10, 5→6 (V), 5→7 (F), 6→8, 7→8, 8→10, 9→10, 10→11.

### 4.2 `processar` — N = 15, E = 21, P = 1, V(G) = 8

![CFG processar](diagramas/cfg_processar.png)

| Nó | Linha | Conteúdo | Nó | Linha | Conteúdo |
|---|---|---|---|---|---|
| 1 | L26 | `subtotal = 0` (entrada) | 9 | L34 | `subtotal = subtotal * 0.90` |
| 2 | L28 | `int i = 0` | 10 | L36 | `total = subtotal + calcularAcrescimo(...)` |
| 3 | L28 | `i < precos.length` | 11 | L37 | `if (total >= 0)` |
| 4 | L29 | `if (precos[i] >= 0)` | 12 | L38–L39 | `ultimoTotal = total; aprovado = true` |
| 5 | L30 | `subtotal += precos[i]` | 13 | L41–L43 | `catch (RuntimeException e) { }` |
| 6 | L28 | `i++` | 14 | L44 | `return aprovado` |
| 7 | L33 | `vip` | 15 | — | saída |
| 8 | L33 | `subtotal > 100` | | | |

**Arestas normais (18):** 1→2, 2→3, 3→4 (V), 3→7 (F), 4→5 (V), 4→6 (F), 5→6, 6→3, 7→8 (V), 7→10 (F), 8→9 (V), 8→10 (F), 9→10, 10→11, 11→12 (V), 11→14 (F), 12→14, 14→15.
**Arestas excepcionais (3):** 3→13, 10→13, 13→14.

## 5. Cálculo de V(G) por método

Fórmula: **V(G) = E − N + 2P**, P = 1.

| Método | E | N | P | V(G) = E − N + 2P |
|---|---|---|---|---|
| `calcularAcrescimo` | 13 | 11 | 1 | 13 − 11 + 2 = **4** |
| `processar` | 21 | 15 | 1 | 21 − 15 + 2 = **8** |
| `processar` sem arestas excepcionais (referência) | 18 | 14 | 1 | 18 − 14 + 2 = **6** |

**Verificação por decisões (predicados + 1):**

- `calcularAcrescimo`: o `switch` com 3 saídas equivale a 2 decisões binárias, mais o `if (parcelas > 1)` = 3 decisões → 3 + 1 = **4** ✔.
- `processar` (sem exceções): `for` (nó 3), `if` do nó 4, `vip` (nó 7), `subtotal > 100` (nó 8) e `total >= 0` (nó 11) = 5 decisões → 5 + 1 = **6** ✔. Cada aresta excepcional sai de um nó que já tem outras saídas (nós 3 e 10) e acrescenta 1 ao número de caminhos: 6 + 2 = **8** ✔ (o nó 13 entra com uma aresta de saída, que não cria decisão).

**Verificação por regiões (grafos planares, sem cruzamento de arestas):**

- `calcularAcrescimo`, 4 regiões = 3 internas + 1 externa. Internas: (2,3,4,10,8,5) entre o ramo PIX e o CREDITO; (2,5,…,8,10,9) entre CREDITO e default; (5,6,8,7) do if/else.
- `processar`, 8 regiões = 7 internas + 1 externa. Internas: (3,4,6) laço com item ignorado; (4,5,6) item somado; (7,8,10) vip sem desconto/limite; (8,9,10) desconto aplicado; (3,7,10,13) excepcional → catch; (10,11,14,13) catch → retorno; (11,12,14) aprovação.

## 6. Caminhos básicos independentes

Conjunto de caminhos linearmente independentes (não é a enumeração de todos os caminhos: o laço de `processar` tem infinitos). Cada caminho introduz ao menos uma aresta nova, o que garante a independência; o número de caminhos é igual a V(G).

### 6.1 `calcularAcrescimo` (V(G) = 4)

| Caminho | Nós percorridos | Condição de execução | Aresta nova |
|---|---|---|---|
| CA-P1 | 1-2-3-4-10-11 | `pagamento` = "PIX" | 2→3, 3→4, 4→10 |
| CA-P2 | 1-2-5-6-8-10-11 | "CREDITO" e `parcelas > 1` | 2→5, 5→6, 6→8, 8→10 |
| CA-P3 | 1-2-5-7-8-10-11 | "CREDITO" e `parcelas <= 1` | 5→7, 7→8 |
| CA-P4 | 1-2-9-10-11 | qualquer outro texto (ex.: "BOLETO", "pix") | 2→9, 9→10 |

Fora do conjunto: `pagamento == null` lança NPE no nó 2 (caso excepcional, testado em CT-06).

### 6.2 `processar` (V(G) = 8)

| Caminho | Nós percorridos | Condição de execução | Aresta nova |
|---|---|---|---|
| PR-P1 | 1-2-3-7-10-11-12-14-15 | `precos` vazio, `vip = false`, pagamento válido | 3→7, 7→10, 10→11, 11→12, 12→14 |
| PR-P2 | 1-2-3-4-5-6-3-7-10-11-12-14-15 | 1 preço ≥ 0, `vip = false` | 3→4, 4→5, 5→6, 6→3 |
| PR-P3 | 1-2-3-4-6-3-7-10-11-12-14-15 | 1 preço negativo (ignorado) | 4→6 |
| PR-P4 | 1-2-3-4-5-6-3-7-8-10-11-12-14-15 | `vip = true` e subtotal ≤ 100 | 7→8, 8→10 |
| PR-P5 | 1-2-3-4-5-6-3-7-8-9-10-11-12-14-15 | `vip = true` e subtotal > 100 | 8→9, 9→10 |
| PR-P6 | 1-2-3-4-5-6-3-7-10-11-14-15 | `total < 0` | 11→14 |
| PR-P7 | 1-2-3-13-14-15 | `precos == null` (NPE em `precos.length`) | 3→13, 13→14 |
| PR-P8 | 1-2-3-7-10-13-14-15 | `pagamento == null` → NPE dentro de `calcularAcrescimo` | 10→13 |

**Importante — PR-P6 é inalcançável com o código real.** `subtotal` só soma valores ≥ 0, é multiplicado por 0,90 e `calcularAcrescimo` devolve ≥ 0 para subtotal ≥ 0; logo `total >= 0` sempre e a aresta 11→14 nunca é percorrida. Ela só é exercitada com um **dublê de teste** que sobrescreve `calcularAcrescimo` (CT-15). A inalcançabilidade é, em si, um achado de análise estática (ID 12 da planilha).

## 7. Matriz de casos de teste e resultados

**Convenções.** *Pré-condição:* "instância nova" = `ultimoTotal = 0` e `aprovado = false`. *Resultado observado:* "igual ao esperado" quando o teste passou (a asserção compara com o valor esperado); em falha, é a mensagem real do JUnit. *Evidência:* nome do teste JUnit, reproduzível com `bash testes/executar.sh`, saída completa em `evidencias/`. Resultados desta execução — original: `TOTAL: 32 | PASSARAM: 20 | FALHARAM: 12`; revisado: `TOTAL: 27 | PASSARAM: 27 | FALHARAM: 0`.

### 7.1 Cobertura dos caminhos básicos e interação (executados no ORIGINAL)

Casos normais, limites, erros e a interação `processar` → `calcularAcrescimo`. Descrevem o comportamento **real** do legado (por isso devem passar).

| ID | Método | Caminho(s) | Entrada | Pré-condição | Resultado esperado | Resultado observado | Situação | Evidência |
|---|---|---|---|---|---|---|---|---|
| CT-01 | calcularAcrescimo | CA-P1 | `("PIX", 100.0, 1)` | instância nova | `0.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct01_pix` |
| CT-02 | calcularAcrescimo | CA-P2 | `("CREDITO", 100.0, 3)` | instância nova | `8.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct02_creditoParcelado` |
| CT-03 | calcularAcrescimo | CA-P3 | `("CREDITO", 100.0, 1)` | instância nova | `3.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct03_creditoAVista` |
| CT-04 | calcularAcrescimo | CA-P4 | `("BOLETO", 100.0, 1)` | instância nova | `0.0` (default, sem acréscimo) | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct04_formaDesconhecida` |
| CT-05 | calcularAcrescimo | CA-P2 (limite parcelas = 2) | `("CREDITO", 100.0, 2)` | instância nova | `8.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct05_creditoLimiteDuasParcelas` |
| CT-06 | calcularAcrescimo | aresta excepcional do nó 2 | `(null, 100.0, 1)` | instância nova | `NullPointerException` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct06_pagamentoNulo_lancaNPE` |
| CT-10 | processar | PR-P1 | `({}, "PIX", false, 1)` | instância nova | `true`; ultimoTotal = `0.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct10_pedidoVazio_aprovadoComTotalZero` |
| CT-11 | processar | PR-P2 | `({50.0, 30.0}, "PIX", false, 1)` | instância nova | `true`; ultimoTotal = `80.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct11_precosValidos` |
| CT-12 | processar | PR-P3 | `({-10.0, 40.0}, "PIX", false, 1)` | instância nova | `true`; ultimoTotal = `40.0` (negativo ignorado) | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct12_precoNegativoIgnorado` |
| CT-13 | processar | PR-P4 (limite VIP = 100) | `({100.0}, "PIX", true, 1)` | instância nova | `true`; `100.0` (sem desconto) | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct13_vipNoLimite_semDesconto` |
| CT-14 | processar | PR-P5 | `({200.0}, "PIX", true, 1)` | instância nova | `true`; `180.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct14_vipAcimaDoLimite_comDesconto` |
| CT-15 | processar | PR-P6 (via dublê) | dublê com acréscimo `-500.0`; `({100.0}, "PIX", false, 1)` | dublê (subclasse) | `false`; ultimoTotal = `0.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct15_totalNegativo_viaDuble` |
| CT-16 | processar | PR-P7 (excepcional) | `(null, "PIX", false, 1)` | instância nova | `false` (NPE engolida); `0.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct16_precosNulo_excecaoEngolida` |
| CT-17 | processar | PR-P8 (excepcional) | `({}, null, false, 1)` | instância nova | `false` (NPE do callee engolida); `0.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct17_pagamentoNulo_excecaoDoCalleeEngolidaPeloCaller` |
| CT-18 | processar → calcularAcrescimo | PR-P5 + CA-P2 | `({200.0}, "CREDITO", true, 3)` | instância nova | `true`; `194.4` (180 × 1,08) | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct18_creditoParceladoComVip` |
| CT-19 | processar → calcularAcrescimo | PR-P2 + CA-P3 | `({100.0}, "CREDITO", false, 1)` | instância nova | `true`; `103.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct19_creditoAVista` |
| CT-20 | processar → calcularAcrescimo | PR-P2 + CA-P4 | `({100.0}, "BOLETO", false, 1)` | instância nova | `true`; `100.0` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct20_formaDesconhecida` |
| CT-21 | processar | PR-P5 (limite 100,01) | `({100.01}, "PIX", true, 1)` | instância nova | `true`; `90.009` | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct21_vipLogoAcimaDoLimite` |
| CT-22 | processar | PR-P3 (só negativos) | `({-5.0, -1.0}, "CREDITO", true, 3)` | instância nova | `true`; `0.0` (total nunca negativo) | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct22_somenteNegativos_totalNuncaNegativo` |
| CT-23 | processar → calcularAcrescimo | catch genérico (via dublê) | dublê que lança `IllegalStateException`; `({10.0}, "PIX", false, 1)` | dublê (subclasse) | `false`; `0.0` (exceção engolida) | igual ao esperado | ✅ passou | `OriginalCaminhosBasicosTest.ct23_falhaInesperadaNoCallee_engolida` |

Cobertura: CA-P1…CA-P4 (CT-01 a CT-04); PR-P1…PR-P8 (CT-10 a CT-17, com PR-P6 via dublê e PR-P7/P8 pelas arestas excepcionais).

### 7.2 Defeitos do legado (testes que afirmam o comportamento CORRETO — falham no original, passam no revisado)

As regras esperadas (R1–R9) estão na seção 8.1.

| ID | Método | Regra | Entrada | Resultado esperado (correto) | Observado no ORIGINAL | Situação original | Observado no REVISADO | Situação revisado | Evidência |
|---|---|---|---|---|---|---|---|---|---|
| FL-01 | processar | R1/R9 | 1º `({100.0}, "PIX", false, 1)`; 2º `({100.0}, null, false, 1)` | 1º `true`; 2º lança `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl01_pagamentoNulo_naoPodeHerdarAprovacaoAnterior` |
| FL-02 | processar | R1/R2 | `(null, "PIX", false, 1)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl02_precosNulo_deveSerRejeitado` |
| FL-03 | processar | R3 | `({-10.0, 40.0}, "PIX", false, 1)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl03_precoNegativo_deveSerRejeitado` |
| FL-04 | processar | R3 | `({NaN, 10.0}, "PIX", false, 1)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl04_precoNaN_deveSerRejeitado` |
| FL-05 | processar | R4 | `({}, "PIX", false, 1)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl05_pedidoVazio_deveSerRejeitado` |
| FL-06 | processar | R3 | `({1e308, 1e308}, "PIX", false, 1)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl06_somaInfinita_deveSerRejeitada` |
| FL-07 | processar | R5 | 1º `({50.0}, "PIX", false, 1)`; 2º `({0.0}, "PIX", false, 1)` | 2º devolve `false`; ultimoTotal continua `50.0` | `pedido de valor zero foi aprovado` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl07_pedidoValorZero_naoAprovado` |
| FL-08 | calcularAcrescimo | R6 | `("credito", 100.0, 3)` | `8.0` | `expected:<8.0> but was:<0.0>` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl08_creditoEmMinusculas_deveCobrarAcrescimo` |
| FL-09 | calcularAcrescimo | R6 | `("BOLETO", 100.0, 1)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl09_formaDesconhecida_deveSerRejeitada` |
| FL-10 | calcularAcrescimo | R7 | `("CREDITO", 100.0, 0)` e `(…, -2)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl10_parcelasInvalidas_deveSerRejeitada` |
| FL-11 | calcularAcrescimo | R2 | `(null, 100.0, 1)` | `IllegalArgumentException` | `unexpected exception type thrown; expected:<java.lang.IllegalArgumentException> but was:<java.lang.NullPointerException>` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl11_pagamentoNuloNoCalculo_deveSerArgumentoInvalido` |
| FL-12 | calcularAcrescimo | R8 | `("CREDITO", -100.0, 3)` e `(…, NaN, 3)` | `IllegalArgumentException` | `expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown` | ❌ falhou | igual ao esperado | ✅ passou | `FalhasLegadoTest.fl12_subtotalInvalido_deveSerRejeitado` |

**Explicação técnica de cada falha no original:**

- **FL-01** — O NPE de `switch(null)` (L8) é capturado em L41 e ignorado; L44 devolve o atributo `aprovado`, ainda `true` do 1º pedido. O 2º pedido, inválido, é informado como aprovado.
- **FL-02** — `precos.length` (L28) lança NPE, engolido em L41; o método devolve `false` só porque nenhum pedido foi aprovado antes, sem nenhum aviso.
- **FL-03** — `if (precos[i] >= 0)` (L29) descarta o item negativo: o pedido de R$ 40 é aprovado como se o item não existisse.
- **FL-04** — `NaN >= 0` é falso, então o item some em silêncio (mesmo mecanismo da L29).
- **FL-05** — Laço com 0 iterações; subtotal 0; `total >= 0` (L37) é verdadeiro: pedido vazio aprovado.
- **FL-06** — A soma estoura para `Infinity`, que passa em `total >= 0`: pedido aprovado com total infinito.
- **FL-07** — `total >= 0` (L37) é sempre verdadeiro; o pedido de valor zero é aprovado e sobrescreve `ultimoTotal`.
- **FL-08** — `switch` diferencia maiúsculas: "credito" cai no `default` (L19–L20) e não paga acréscimo.
- **FL-09** — O `default` devolve 0 em vez de rejeitar a forma de pagamento desconhecida.
- **FL-10** — `parcelas > 1` (L13) é falso para 0 e negativos, que caem silenciosamente no ramo "à vista" (3%).
- **FL-11** — O legado lança `NullPointerException` (L8) sem mensagem; o contrato esperado é erro de argumento descritivo.
- **FL-12** — Não há validação do subtotal: devolve acréscimo negativo (`-8.0`) ou `NaN`.

### 7.3 Testes específicos da versão revisada

| ID | Método | Entrada | Resultado esperado | Resultado observado | Situação | Evidência |
|---|---|---|---|---|---|---|
| RV-01 | calcularAcrescimo | `("PIX", 100.0, 1)` | `0.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv01_pix` |
| RV-02 | calcularAcrescimo | `("CREDITO", 100.0, 3)` | `8.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv02_creditoParcelado` |
| RV-03 | calcularAcrescimo | `("CREDITO", 100.0, 1)` | `3.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv03_creditoAVista` |
| RV-04 | calcularAcrescimo | `("CREDITO", 100.0, 2)` | `8.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv04_creditoLimiteDuasParcelas` |
| RV-05 | processar | `({50.0, 30.0}, "PIX", false, 1)` | `true`; `80.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv05_precosValidos` |
| RV-06 | processar | `({100.0}, "PIX", true, 1)` | `true`; `100.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv06_vipNoLimite_semDesconto` |
| RV-07 | processar | `({100.01}, "PIX", true, 1)` | `true`; `90.009` | igual ao esperado | ✅ passou | `RevisadoTest.rv07_vipAcimaDoLimite_comDesconto` |
| RV-08 | processar | `({200.0}, "CREDITO", true, 3)` | `true`; `194.4` | igual ao esperado | ✅ passou | `RevisadoTest.rv08_creditoParceladoComVip` |
| RV-10 | calcularAcrescimo | `("  Credito ", 100.0, 3)` | `8.0` (normalizado) | igual ao esperado | ✅ passou | `RevisadoTest.rv10_formaPagamentoNormalizada` |
| RV-11 | calcularAcrescimo | `("PIX", 100.0, 0)` | `0.0` (parcelas irrelevante no PIX) | igual ao esperado | ✅ passou | `RevisadoTest.rv11_pixIgnoraParcelas` |
| RV-12 | processar | 80,0 aprovado; depois `({10.0}, "BOLETO", false, 1)` | `IllegalArgumentException`; ultimoTotal continua `80.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv12_pedidoInvalido_preservaEstado` |
| RV-13 | processar | `({10.0}, PIX)` e depois `({20.0}, CREDITO, 1 parcela)` | ambos `true`; ultimoTotal = `20.6` | igual ao esperado | ✅ passou | `RevisadoTest.rv13_doisPedidosValidos` |
| RV-14 | processar | dublê com acréscimo `-500.0`; `({100.0}, "PIX", false, 1)` | `false`; ultimoTotal `0.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv14_totalNaoPositivo_viaDuble` |
| RV-15 | processar | dublê que lança `IllegalStateException` | exceção propaga; ultimoTotal `0.0` | igual ao esperado | ✅ passou | `RevisadoTest.rv15_falhaInesperadaPropaga` |
| RV-16 | processar | `({-1.0}, "PIX", false, 1)` | `IllegalArgumentException` com "índice 0" na mensagem | igual ao esperado | ✅ passou | `RevisadoTest.rv16_mensagemDeErroDescritiva` |

### 7.4 Condições externas difíceis de induzir e estratégias de simulação (item 2.6)

Este cenário não tem recursos externos (arquivo, banco, rede), então todos os caminhos dependem apenas dos argumentos, exceto:

| Caminho | Dificuldade | Estratégia usada / adequada |
|---|---|---|
| PR-P6 (`total < 0`) | Inalcançável com a implementação real | **Dublê por herança** (stub): subclasse anônima que sobrescreve `calcularAcrescimo` (método `public` e não `final`) e devolve `-500.0` (CT-15, RV-14). Equivalente a um *spy* do Mockito. |
| `catch` com exceção diferente de NPE | O código real só lança NPE | Stub que lança `IllegalStateException` (CT-23, RV-15), provando que o `catch` engole **qualquer** `RuntimeException`. |
| PR-P7 e PR-P8 (NPE) | Fáceis: bastam argumentos `null` | Entrada direta (CT-16, CT-17). |
| Concorrência (ID 15 da planilha) | Falha intermitente, difícil de reproduzir | **Não testada** (ver limitações); exigiria teste com várias threads ou ferramenta como jcstress. |
| `OutOfMemoryError`/`StackOverflowError` | Não são `RuntimeException` | Não modelados nem testados. |

## 8. Correções implementadas e comparação antes/depois

### 8.1 Regras de comportamento adotadas na versão revisada

O enunciado não traz uma especificação formal; as regras abaixo são **decisões de projeto** deste trabalho, tomadas para eliminar os defeitos da análise estática. Podem ser trocadas se o professor definir outra regra, mas então os testes `FalhasLegadoTest` devem ser ajustados.

| Regra | Descrição |
|---|---|
| R1 | Nenhuma exceção é engolida; pedido rejeitado por exceção não altera o estado anterior. |
| R2 | Argumentos nulos (`precos`, `pagamento`) geram `IllegalArgumentException` com mensagem. |
| R3 | Preço negativo, `NaN`, infinito ou soma infinita é rejeitado (não é descartado em silêncio). |
| R4 | Pedido sem itens é rejeitado. |
| R5 | Pedido só é aprovado se `total > 0` (substitui o teste `total >= 0`, sempre verdadeiro). |
| R6 | Forma de pagamento sem diferenciar maiúsculas/minúsculas e com `trim`; valor desconhecido é rejeitado. |
| R7 | Para CREDITO, `parcelas >= 1`; para PIX, `parcelas` é irrelevante. |
| R8 | Subtotal passado a `calcularAcrescimo` deve ser finito e ≥ 0. |
| R9 | O retorno de `processar` é o resultado do **pedido atual** (o atributo `aprovado` foi removido). |

### 8.2 Alterações feitas (em `revisado/ProcessadorPedidos.java`) e justificativas

| Problema (ID da planilha) | Correção | Teste que comprova |
|---|---|---|
| `catch` vazio (8) | Removido; exceções propagam | FL-01, RV-15 |
| Retorno obsoleto de `aprovado` (9) | Atributo removido; `processar` devolve o resultado do pedido atual; `ultimoTotal` só muda no fim, após tudo validado | FL-01, FL-07, RV-12 |
| NPE não tratado (5) | `IllegalArgumentException` explícita | FL-02, FL-11 |
| Preços inválidos descartados (10) | Validação por item (mensagem com o índice) | FL-03, FL-04, FL-06, RV-16 |
| Pagamento/parcelas sem validação (11) | `enum FormaPagamento` com normalização; parcelas ≥ 1 no crédito | FL-08, FL-09, FL-10, RV-10, RV-11 |
| `total >= 0` morto, pedido vazio (12) | Regra `total > 0` e pedido vazio rejeitado | FL-05, FL-07, RV-14 |
| Concorrência (15) | `processar` e `getUltimoTotal` `synchronized` | (não testado — limitação) |
| Documentação, literais, responsabilidades, redundância (1, 3, 16, 17) | Javadoc, constantes nomeadas, métodos auxiliares `somarPrecos`/`validarValorMonetario`, `return` direto | revisão de código; regressão numérica RV-01 a RV-08 |

### 8.3 Comparação original × revisado

| Critério | Original | Revisado |
|---|---|---|
| **Segurança / integridade** | Entradas não validadas; erros sem log; infinito e NaN aceitos | Toda entrada validada; valores finitos e ≥ 0 |
| **Confiabilidade** | Pedido inválido pode ser "aprovado" (estado obsoleto); pedido vazio aprovado; "credito" sem acréscimo | Resultado do pedido atual; estado só muda em sucesso; pagamento normalizado |
| **Tratamento de erros** | `catch (RuntimeException)` vazio | Falha explícita com `IllegalArgumentException` e mensagem; sem captura vazia |
| **Legibilidade** | Sem documentação, literais mágicos, atribuições repetidas | Javadoc, constantes, enum, métodos pequenos |
| **Testes** | 12 de 12 testes de defeitos falham | 27 de 27 passam |
| **Complexidade ciclomática** (predicados + 1, `&&`/`||` contados por operando) | `calcularAcrescimo` **4**; `processar` **8** (6 sem exceções) | `calcularAcrescimo` **4**; `processar` **4**; auxiliares: `somarPrecos` 4, `validarValorMonetario` 4, `FormaPagamento.de` 4 |

A complexidade de `processar` caiu de 8 para 4, mas parte dela foi para métodos auxiliares (validação), então a lógica total não diminuiu: **ficou distribuída**, cada método ficou mais fácil de testar e a V(G) de `calcularAcrescimo` permaneceu 4. O valor do V(G) do revisado foi contado por predicados, não por um novo desenho de grafo (o item 3.6 do enunciado dispensa manter o mesmo V(G)).

## 9. Limitações

- Os valores monetários continuam em `double` para manter as assinaturas do legado; em produção, recomenda-se `BigDecimal` com arredondamento definido.
- As regras R1–R9 são decisões deste trabalho (o enunciado não traz especificação); outro critério pode mudar o resultado esperado de alguns testes.
- Concorrência (`synchronized`) foi aplicada mas **não testada**.
- A matriz de testes cobre os caminhos básicos, mas **não** é cobertura de todos os caminhos nem de condição múltipla (MC/DC); `&&` foi tratado como duas decisões no grafo, porém só os valores de `vip` e `subtotal` necessários aos caminhos foram exercitados.
- PR-P6 só é alcançável com dublê; a inalcançabilidade foi demonstrada por raciocínio (seção 6.2) e por CT-22, não por prova formal.
- Os comandos em Windows (Prompt de Comando) não foram executados neste ambiente (que é Linux); a execução foi validada com `bash` (Linux/Git Bash).
- Os grafos foram desenhados com Graphviz (`neato` com posições fixas no segundo); a numeração dos nós e as linhas seguem o arquivo `original/ProcessadorPedidos.java`.

## 10. Conclusão e referências

A análise mostrou que o legado concentra o risco em **um único ponto**: o `catch (RuntimeException)` vazio combinado ao atributo `aprovado` que nunca é reiniciado, o que permite a um pedido que falhou ser informado como aprovado. Os grafos (V(G) = 4 e 8) e os oito caminhos básicos de `processar` orientaram os testes; 12 testes falham no original (cada um com explicação técnica) e os mesmos 12 passam na versão revisada, junto com os testes de regressão e de novos comportamentos (27 de 27).

**Referências**

- McCabe, T. J. *A Complexity Measure*. IEEE Transactions on Software Engineering, SE-2(4), 1976.
- Pressman, R. S.; Maxim, B. R. *Engenharia de Software: uma abordagem profissional*. Capítulo sobre teste de caixa branca e caminho básico.
- Material e enunciado da disciplina Testes de Software (UniFacens).
- JUnit 4.13.2 (https://junit.org/junit4/) e Graphviz (https://graphviz.org/).
