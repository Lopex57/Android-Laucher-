# Documentação do Início

Referente à versão 1.10.

## Sumário

1. [Objetivo e decisões](#objetivo-e-decisões)
2. [As telas](#as-telas)
3. [Como o Android reconhece o launcher](#como-o-android-reconhece-o-launcher)
4. [Do celular à tela: o caminho dos dados](#do-celular-à-tela-o-caminho-dos-dados)
5. [Arquivo por arquivo](#arquivo-por-arquivo)
6. [Padronização dos ícones](#padronização-dos-ícones)
7. [Busca](#busca)
8. [Gesto de arrastar](#gesto-de-arrastar)
   - [Movimentos](#movimentos)
9. [Aplicativos recentes](#aplicativos-recentes)
10. [Opções ao segurar](#opções-ao-segurar)
11. [Pastas](#pastas)
12. [Fundo preto](#fundo-preto)
13. [Previsão do tempo](#previsão-do-tempo)
14. [Calendário](#calendário)
15. [Widgets](#widgets)
16. [O que fica salvo](#o-que-fica-salvo)
17. [Visual](#visual)
18. [Desempenho](#desempenho)
19. [Permissões e privacidade](#permissões-e-privacidade)
20. [Geração do instalador](#geração-do-instalador)
21. [Como fazer mudanças comuns](#como-fazer-mudanças-comuns)
22. [Limitações conhecidas](#limitações-conhecidas)
23. [O que foi testado](#o-que-foi-testado)
24. [Histórico de versões](#histórico-de-versões)

## Objetivo e decisões

O objetivo é reduzir distração: poucos aplicativos à vista, sem cores disputando atenção, e um passo a mais para abrir o que não é essencial. A segunda exigência é não deixar o celular mais lento.

| Decisão | Motivo |
|---|---|
| Kotlin com os componentes do próprio Android | Um launcher conversa o tempo todo com o sistema. Sem bibliotecas, o instalador fica pequeno e abre rápido |
| Uma só `Activity` para todas as telas | A troca é imediata, sem criar nem destruir telas |
| Movimento só onde ele explica algo | Mostra de onde a pasta saiu ou para onde o item foi. Trocar ícone, cidade e criação de pasta continuam aparecendo de uma vez |
| Do iOS, o movimento e não o vidro | Transparência com desfoque atrapalha a leitura e dá trabalho para o celular. O fundo continua preto absoluto |
| Fundo preto puro | Em telas OLED, pontos pretos ficam apagados |
| No máximo cinco itens no início | O limite faz parte da proposta: o resto fica nas pastas e na lista de aplicativos |
| A pasta abre no lugar dos itens | Nenhuma janela por cima, e as linhas continuam com o mesmo tamanho e o mesmo jeito de tocar |
| Tudo se organiza ao segurar um item | Arrastar sem segurar já serve para abrir a lista. Segurar primeiro diferencia os dois gestos |
| Internet só para a previsão do tempo | O launcher fala com um único serviço, o Open-Meteo, e só envia a cidade digitada. Não usa a localização do celular |

## As telas

### Início

Mostra hora, data, a [previsão do tempo](#previsão-do-tempo) e até cinco itens, que podem ser aplicativos ou [pastas](#pastas). Tocar em uma pasta mostra os aplicativos dela no mesmo lugar. Arrastar para cima abre a lista de aplicativos. Tocar no horário ou na data abre o [calendário](#calendário). Segurar o relógio ou a previsão mostra as opções deles, com a de remover. A ajuda dos [aplicativos recentes](#aplicativos-recentes) fica nas do relógio.

Três avisos podem aparecer embaixo dos itens. Enquanto uma pasta ou o calendário estão abertos, eles saem da tela:

| Aviso | Quando aparece |
|---|---|
| Usar como tela inicial | Enquanto o launcher não for o padrão |
| Usar fundo preto | Depois de virar padrão, se o papel de parede não for preto. O × dispensa de vez |
| Arraste para cima para ver os aplicativos | Até o gesto ser usado pela primeira vez. Com o leitor de tela ligado, fica sempre, e pode ser tocado |

Na primeira abertura, os itens são escolhidos automaticamente: telefone, mensagens, agenda, câmera e música. Os que não forem encontrados ficam de fora.

### Lista de aplicativos

Começa pelas [pastas](#pastas), em ordem alfabética, e depois traz os aplicativos que não estão em nenhuma. O botão ao lado do título cria uma pasta. Tocar em uma mostra os aplicativos dela embaixo, perto do polegar, no lugar da lista. O teclado só abre ao tocar no campo de busca, para a lista aparecer inteira. A lista é filtrada a cada letra, e confirmar no teclado abre o melhor resultado. A busca acha também as pastas e quem está dentro delas, com o nome da pasta ao lado.

O campo de busca fica embaixo, perto do polegar. Os resultados crescem de baixo para cima, com o melhor junto do campo e destacado. O × fecha a busca. À direita, a faixa de letras leva direto a uma parte da lista, como explicado em [Movimentos](#movimentos). No código, esta tela se chama `BUSCA`.

### Trocar ícone

Abre pelas opções, para um aplicativo ou uma pasta. Para um aplicativo, permite escolher um entre 35 desenhos ou voltar ao ícone automático. Para uma pasta, o desenho escolhido fica dentro do contorno dela, e a primeira opção é a pasta vazia. A escolha só vale depois de tocar em "Usar este ícone".

### Escolher a cidade

Abre ao tocar no tempo antes de haver uma cidade, ou no nome da cidade embaixo dos próximos dias. Tem o mesmo jeito da lista de aplicativos: seta de voltar, campo de busca e resultados com o nome e o estado. A busca acontece quando você para de digitar, a partir de duas letras. Tocar em uma cidade volta ao início, que já começa a buscar a previsão. No código, esta tela se chama `CIDADE`.

### Criar e editar uma pasta

Tem o ícone, que abre a escolha dos desenhos, o nome da pasta, a lista de aplicativos com uma marca em cada um e um botão no fim. Os que já estão na pasta vêm primeiro. Quem está em outro lugar traz isso escrito ao lado, como "no início" ou o nome da outra pasta, porque vai sair de lá. Nada muda até tocar em "Criar pasta" ou "Salvar". No código, esta tela se chama `PASTA`.

### Navegação

| Situação | Resultado |
|---|---|
| Arrastar para cima no início | Abre a lista |
| Puxar a lista para baixo | Rola até o topo e, continuando, vai para o início |
| Voltar com as opções abertas | Só fecha as opções |
| Voltar com uma pasta aberta, no início ou na lista | Fecha a pasta |
| Voltar com o calendário aberto | Fecha o calendário |
| Voltar ao escolher o ícone de uma pasta que está sendo criada | Volta para a criação, sem trocar o ícone |
| Voltar ao criar ou editar uma pasta | Volta para a tela de onde ela foi aberta, sem salvar |
| Arrastar para cima com uma pasta aberta | Abre a lista. Na volta, a pasta está fechada |
| Voltar na troca de ícone | Volta para a tela de onde ela foi aberta |
| Voltar na lista | Vai para o início |
| Voltar no início | Nada acontece, se for a tela inicial padrão |
| Botão ou gesto de início | Vai para o início e fecha a pasta ou o calendário |
| Sair para outro aplicativo | A tela volta para o início, a pasta e o calendário fecham e a busca é limpa |

## Como o Android reconhece o launcher

No `AndroidManifest.xml`, a `MainActivity` responde a dois chamados:

- `MAIN` + `HOME` + `DEFAULT`: faz o Android oferecer o aplicativo como tela inicial;
- `MAIN` + `LAUNCHER`: permite abri-lo como um aplicativo comum antes de defini-lo como padrão.

Outras configurações importantes:

| Configuração | Para que serve |
|---|---|
| `launchMode="singleTask"` | Garante uma única cópia da tela inicial |
| `taskAffinity=""` | Mantém o launcher separado dos outros aplicativos |
| `stateNotNeeded="true"` | Pode ser recriado sem estado salvo |
| `windowSoftInputMode="adjustResize"` | A lista encolhe quando o teclado abre |
| `<queries>` | A partir do Android 11, sem isso o sistema esconderia os outros aplicativos |

Para virar o padrão, o código usa `RoleManager` do Android 10 em diante. Nos anteriores, abre a tela de configuração do sistema.

## Do celular à tela: o caminho dos dados

```mermaid
sequenceDiagram
    participant M as MainActivity
    participant C as Catalogo
    participant V as Conversor
    participant A as Android
    M->>C: iniciar()
    C->>A: registra aviso de mudanças
    C->>A: pede a lista (segunda linha de execução)
    A-->>C: aplicativos
    C->>V: imagens já guardadas
    C-->>M: receberApps(lista), na linha principal
    M->>M: desenha o início e a lista
    opt faltam ícones: primeira abertura ou aplicativo novo
        C->>V: converte os do início e das pastas
        C-->>M: receberApps(lista)
        C->>V: converte os outros
        C-->>M: receberApps(lista)
    end
```

Quando algo é instalado, atualizado ou removido, o Android avisa o `Catalogo`. Ele espera 400 milésimos de segundo, para juntar avisos seguidos, e refaz a lista uma vez.

A lista nunca espera pelos ícones. Na primeira abertura depois de instalar ou atualizar o launcher, os nomes aparecem logo e os ícones entram em seguida. Nas outras, tudo já vem do arquivo.

## Arquivo por arquivo

Todos ficam em `app/src/main/java/com/lopex57/inicio`.

### `MainActivity.kt`

A tela inicial e tudo o que responde a toques.

| Parte | Função |
|---|---|
| `onCreate` | Carrega a fonte, monta as telas e inicia o catálogo |
| `onStart` / `onStop` | Liga e desliga o aviso de minuto do relógio; ao sair, volta ao início |
| `onNewIntent` | Trata o botão de início com o launcher já aberto |
| `mostrar` | Troca de tela |
| `receberApps` | Recebe a lista e define os itens do início na primeira vez |
| `montarInicio` | Põe na tela os itens do início ou, com uma pasta aberta, os aplicativos dela |
| `abrirPasta`, `fecharPasta` | Pedem à `Fileira` os itens da pasta ou os do início |
| `montarLista` | Põe na lista as pastas e os aplicativos soltos, e atualiza a pasta que estiver aberta nela |
| `abrirPastaDaLista`, `fecharPastaDaLista` | Pedem à `PastaNaLista` o caminho de ida e o de volta |
| `abrirCalendario`, `fecharCalendario` | Trocam os itens do início pelo calendário e de volta |
| `filtrar`, `fecharBusca` | Aplicam e limpam a busca |
| `prepararToques` | Liga a resposta ao toque e a mudança de ordem |
| `onRestart` | Faz o início terminar de chegar quando você volta de um aplicativo |
| `dispatchTouchEvent` | Vê os toques antes das telas e os oferece à `Ordem`, à `Transicao` e ao `Aperto` |
| `aoPararTransicao` | Limpa a busca e atualiza os avisos, depois que o movimento termina |
| `abrirOpcoes` | Decide o que aparece ao segurar um aplicativo ou uma pasta |
| `porNoInicio`, `tirarDoInicio`, `escolherPasta`, `porNaPasta`, `tirarDaPasta`, `atualizar`, `excluir` | O que cada opção faz |
| `mudar`, `mostrarRecado` | Guardam a mudança e mostram o recado com "Voltar atrás" |
| `abrirFormulario`, `salvarPasta` | Tela de criar e editar uma pasta |
| `trocarIcone`, `escolherDesenho` | Tela de troca |
| `atualizarAvisos` | Decide quais avisos aparecem no início |
| `ajustarAltura` | Encolhe as linhas em telas baixas |
| `desenharIcone` | Decide qual imagem mostrar para um aplicativo |
| `ajustarBordas` | Reserva espaço para as barras do sistema e o teclado |
| `ehPadrao`, `pedirParaSerPadrao` | Situação de tela inicial padrão |

`ListaDeApps`, `GradeDeDesenhos` e `GradeDaPasta` são os adaptadores da lista e das grades. Todos reaproveitam as linhas que saem da tela.

### `Pastas.kt`

As regras do início e das pastas, sem nada do Android. `Pasta` tem o código, o nome e os aplicativos. `Arrumacao` tem os itens e as pastas, e uma função para cada mudança possível. Ela nunca muda: cada função devolve uma arrumação nova, e a anterior serve para voltar atrás. Também lê e escreve o que fica salvo. Explicado em [Pastas](#pastas).

### `Opcoes.kt`

O que aparece ao segurar um item: as opções e o painel que pergunta a pasta. Uma cópia do item segurado fica por cima da sombra. Recebe prontas as opções e o que cada uma faz, sem saber o que são aplicativos ou pastas.

### `Formulario.kt`

A tela de criar e editar uma pasta. Guarda o que está marcado e não salva nada: a `MainActivity` lê o nome e os escolhidos quando o botão é tocado.

### `PastaNaLista.kt`

Uma pasta aberta na lista. Esconde a linha de verdade, põe uma igual por cima, em uma `Fileira`, e a leva até perto do polegar enquanto a lista some. Ao fechar, faz o caminho de volta e devolve a linha.

### `Recado.kt`

A mensagem curta que aparece depois de uma mudança. Some em seis segundos, e só existe uma por vez.

### `Calendario.kt`

O calendário que abre ao tocar no horário. Preenche os dias e as datas do mês e troca de mês pelas setas ou ao arrastar para o lado. As vistas dos dias são montadas uma vez, logo depois da lista de aplicativos, e reaproveitadas em todos os meses.

### `Datas.kt`

Os feriados e as outras datas de qualquer ano, sem nada do Android. Explicado em [Calendário](#calendário).

### `Protecao.kt` e `Socorro.kt`

Se o launcher falhar, `Protecao` abre a tela de `Socorro`, que mostra o erro para copiar e a lista de aplicativos, para o celular continuar em uso. Ela roda em outro processo e não usa nada das outras telas, porque o defeito pode estar em qualquer uma. O texto do erro traz a versão, o modelo do celular, a versão do Android e o caminho no código, e só sai do celular se você o copiar.

### `Widgets.kt`, `Vitrine.kt` e `Prateleira.kt`

`Widgets` conversa com o serviço de widgets do Android: pede o número, a autorização e a vista de cada um, e cuida de segurar e mudar o tamanho. `Vitrine` guarda a lista e tem as contas de altura, que os testes conferem. `Prateleira` empilha os widgets no espaço que há. Toda chamada ao serviço passa por `tentar`, porque uma falha de outro aplicativo não pode derrubar a tela inicial.

### `EscolhaDeWidget.kt` e `Espelho.kt`

O primeiro monta a tela de escolha, com a imagem de cada widget carregada fora da linha principal e no máximo 12 na memória. O segundo repete o widget segurado, ou só o relógio ou a previsão, por cima da sombra.

### `Medidas.kt`

Contas de posição, sem nada do Android: onde as opções começam, em que lugar cai um item arrastado e a altura das linhas do início, da lista e dos dias do calendário.

### `Mola.kt` e `Movimento.kt`

`Mola` é um valor que vai até o destino e guarda a velocidade. Só faz contas. `Movimento` avança as molas a cada quadro da tela e para quando todas param. Explicado em [Movimentos](#movimentos).

### `Aperto.kt`

Encolhe e escurece o que está embaixo do dedo assim que ele encosta. Só observa os toques, sem tomar nenhum.

### `Fileira.kt`

Os itens do início ou de uma pasta aberta na lista. Recebe a lista do que deve aparecer e desliza cada linha para o lugar dela. É quem faz a pasta abrir e fechar e quem leva um item arrastado.

### `Ordem.kt`

Decide quando segurar e arrastar passa a mudar a ordem, em vez de mostrar as opções.

### `Letras.kt` e `Indice.kt`

`Indice` acha as letras que existem na lista e qual está embaixo do dedo. `Letras` mostra a faixa, a letra grande e escurece os outros aplicativos.

### `Teclado.kt`

Do Android 11 em diante, faz o campo de busca e os resultados subirem e descerem junto com o teclado. Antes disso, a troca é de uma vez.

### `Camada.kt`

O fundo das opções. Enquanto elas somem, deixa os toques passarem.

### `Tempo.kt`

Tudo o que a previsão decide, sem nada do Android, para poder ser testado no computador: o céu de cada código do tempo, a parte do dia, o desenho de cada céu, a leitura da resposta do Open-Meteo, o que aparece na tela e quando buscar de novo. Também lê os resultados da busca de cidades e monta os endereços.

### `Json.kt`

Lê as respostas do Open-Meteo. É um leitor pequeno, feito aqui para o aplicativo continuar sem bibliotecas.

### `Clima.kt`

Busca a previsão e as cidades fora da linha principal, guarda a última previsão que deu certo e avisa a tela quando algo muda. Descarta respostas que chegam tarde, como a de uma cidade que já foi trocada.

### `Catalogo.kt`

Obtém os aplicativos com `LauncherApps`, a interface do Android feita para launchers. Inclui o perfil de trabalho, se existir, e deixa de fora o próprio launcher.

Também descobre qual aplicativo faz cada função neste celular, por exemplo, qual é o de câmera. Para cada tipo, tenta o padrão do sistema e, se não houver, procura entre os que vieram de fábrica. São 13 tipos: telefone, mensagem, agenda, câmera, música, e-mail, mapa, fotos, contatos, navegador, calculadora, relógio e configurações.

### `Conversor.kt`

Desenha cada ícone em uma mesa grande, chama as contas de `Traco.kt` e `Enquadramento.kt` e guarda o resultado. Explicado em [Padronização dos ícones](#padronização-dos-ícones).

### `Traco.kt`

Separa o símbolo do fundo. Há uma função para cada tipo de ícone: `deUmaCor`, `dasCamadas`, `daImagem`, `doIconeAntigo` e `inteiro`. Trabalha só com listas de números, sem depender do Android, e por isso pode ser testada em qualquer computador.

### `Enquadramento.kt`

Mede o símbolo, garante que ele caiba inteiro e o reduz para os pontos exatos da tela. Também só faz contas.

### `Gaveta.kt`

Decide para onde a tela vai a cada movimento do dedo e como ela termina ao soltar. Só faz contas, sem depender do Android, e por isso tem testes automáticos. Explicado em [Gesto de arrastar](#gesto-de-arrastar).

### `Transicao.kt`

Leva as contas da `Gaveta` para a tela: recebe os toques, acompanha os quadros e muda a posição e a transparência do início e da lista.

### `Recentes.kt`

Mostra a orientação para destravar os recentes e abre a página do launcher de fábrica. Explicado em [Aplicativos recentes](#aplicativos-recentes).

### `FundoPreto.kt`

Aplica o papel de parede preto e verifica se ele já é preto. Explicado em [Fundo preto](#fundo-preto).

### `Desenho.kt`

Lista os 35 desenhos. Cada um tem um código, usado para salvar, o arquivo da imagem, o da pasta com ele dentro e um nome, lido em voz alta pelo leitor de tela.

### `Preferencias.kt`

Lê e grava o que está no início, as pastas, os ícones trocados e a previsão.

### `Texto.kt`

- `simplificar`: tira acentos e maiúsculas, para comparar nomes;
- `notaDaBusca`: ordena os resultados.

### `Modelo.kt`

`App` é um aplicativo, com nome, imagem e identificação.

Cada aplicativo é identificado por uma `chave`, formada pelo componente do Android e pelo número do perfil. Assim, o mesmo aplicativo no perfil pessoal e no de trabalho não se confunde.

## Padronização dos ícones

### Qual imagem aparece

O código usa a primeira opção disponível:

1. o desenho escolhido por você;
2. o desenho automático, se for um dos 13 tipos conhecidos;
3. o ícone convertido.

### Do ícone original à tela

1. **Origem.** O ícone é pedido ao Android na maior resolução que o aplicativo tiver.
2. **Mesa.** Ele é desenhado inteiro, sem recorte, em 432 por 432 pontos. É o tamanho máximo de uma camada: 108 dp com 4 pontos por dp.
3. **Símbolo.** O fundo é retirado e sobra o símbolo, em branco.
4. **Medida.** O código acha os limites de tudo o que é visível e escolhe um quadro em que isso caiba com folga.
5. **Redução.** A imagem é reduzida para os pontos exatos de cada lugar em que aparece.

### Por que nada sai cortado

- As camadas de um ícone têm 108 dp de lado, e normalmente só os 72 do meio aparecem. Aqui a camada inteira é desenhada e medida, e nada é recortado antes disso.
- O símbolo ocupa no máximo 82% da imagem. Se for maior, o quadro cresce até ele caber. Os que já cabiam continuam do mesmo tamanho.
- Se o desenho encosta na beirada da camada, ele continua para fora dela. Nesse caso, aparece o ícone inteiro, com os 72 dp visíveis e os cantos arredondados.
- Nas telas, nenhuma linha usa margem negativa. O Android corta o que passa da borda da linha, e até a 1.4 os ícones ficavam 4 dp para fora dela.

### Por que sai nítido

- **Um tamanho para cada lugar.** A lista usa 30 dp, o início 32 dp e a prévia da troca de ícone 88 dp. Cada um tem a sua imagem, com os pontos exatos, e a tela não precisa esticar nem encolher nada.
- **Medidas em um lugar só.** Elas ficam em `res/values/medidas.xml`, e as telas e o conversor leem dali. O Android arredonda as duas do mesmo jeito.
- **Média por área.** Cada ponto da tela é a média exata do pedaço da mesa que ele cobre. O filtro comum olha só quatro pontos.
- **Encaixe.** O lado maior do símbolo ocupa um número inteiro de pontos, e as bordas de cima e da esquerda caem na divisa entre dois. As linhas retas ficam firmes.
- **Contorno refeito.** Se o aplicativo só traz uma imagem pequena, o contorno que ficaria borrado ao ampliar é refeito. Os tons lisos não mudam.

### Como a conversão decide

```mermaid
flowchart TD
    A[Ícone original] --> B{Android 13+ e traz<br>versão de uma cor?}
    B -- sim --> C[Símbolo branco]
    B -- não --> D{Tem camadas separadas<br>de fundo e símbolo?}
    D -- sim --> E{Há um símbolo solto<br>na camada da frente?}
    E -- sim --> C
    E -- não --> F{A volta do ícone<br>é lisa?}
    D -- não --> F
    F -- sim --> C
    F -- não --> G[Ícone inteiro,<br>em tons de cinza]
```

### Como o símbolo é separado

O ícone completo é comparado com o fundo, ponto a ponto. O fundo é a camada de trás ou, em ícones de uma imagem só, a cor lisa ou em degradê que explica a volta do ícone.

1. A diferença é a maior entre vermelho, verde e azul, de 0 a 255. Abaixo de 20, é ignorada.
2. Os 30% mais diferentes ficam totalmente brancos. Os demais ficam proporcionalmente transparentes, e assim os detalhes são preservados.
3. Diferenças menores que um oitavo da do símbolo são descartadas.
4. A sombra em volta do símbolo é apagada. Ela é o próprio fundo, mais escuro em muitos graus, e na tela preta viraria um clarão. Uma parte escura do logotipo tem quase toda o mesmo tom, e por isso fica.
5. Se o que sobra cobrir menos de 2,5% ou mais de 80% da área visível, não há símbolo claro.
6. Em ícones de uma imagem só, nada do símbolo pode atravessar a volta. Se atravessar, aparece o ícone inteiro.

Quando a camada de trás tem um desenho além da cor, ele pode ser parte do logotipo. Por isso, a comparação passa a ser com a cor lisa em volta, e as duas partes aparecem.

### Arquivos guardados

As imagens ficam em `icones`, dentro da pasta temporária do aplicativo. O nome tem esta forma:

```
v4_<tamanho>_<chave>_<data da última atualização>.png
```

- Cada aplicativo tem dois arquivos, o da lista e o do início. O da prévia é criado na primeira vez em que a troca de ícone é aberta para ele.
- Quando o aplicativo é atualizado, a data muda e o ícone é refeito.
- Quando as regras de conversão mudam, é preciso aumentar o número depois do `v` em `nomeDoArquivo`. Sem isso, o celular continua mostrando as imagens antigas.
- A cada recarga, os arquivos sem uso são apagados.

## Busca

O texto digitado e os nomes passam por `simplificar`, então "camera", "Câmera" e "CÂMERA" são iguais. Os resultados saem nesta ordem:

1. nomes que começam com o texto;
2. nomes em que outra palavra começa com o texto, como "maps" em "Google Maps";
3. nomes que contêm o texto.

Dentro de cada grupo, vale a ordem alfabética. Na tela a ordem é invertida: o primeiro fica embaixo, junto do campo.

## Gesto de arrastar

### Enquanto o dedo arrasta

1. Até passar da folga padrão do Android para toques, nada muda.
2. Se o dedo andar mais na vertical do que para o lado, e no sentido certo, o item tocado recebe um cancelamento, para não abrir nem mostrar opções.
3. Daí em diante a tela anda junto com o dedo, na mesma medida. São 300 dp de uma tela à outra.
4. A tela que sai some até perto de 40% do caminho, e só então a outra aparece. Assim os nomes das duas não se embolam.
5. Se a lista estava rolada, ela rola até o topo e a tela continua com o mesmo dedo. Subindo de novo, a lista volta a rolar.

### Ao soltar

| Situação | Resultado |
|---|---|
| Dedo a 400 dp por segundo ou mais | Vale o sentido do dedo |
| Dedo mais devagar | Completa se a tela andou mais de um terço do caminho. Se não, volta |
| Menos de 200 ms depois de a lista chegar ao topo | Volta para a lista, porque a intenção pode ser só ir ao topo |
| O Android tomou o gesto para ele | Volta para onde estava |

O fim do movimento é uma mola que não balança. Ela parte da velocidade do dedo, então não há tranco ao soltar. A posição sai de uma fórmula do tempo, igual em telas de 60 ou de 144 quadros por segundo. Um novo toque segura a tela no meio do caminho.

Com as animações do celular desligadas, a tela ainda acompanha o dedo, mas termina de uma vez.

### Por que é leve

Durante o movimento só mudam a posição e a transparência, que a placa de vídeo aplica sem montar as telas de novo. A tela escondida fica `INVISIBLE`, já montada, e o que dá trabalho, como limpar a busca, fica para depois que o movimento termina.

### De onde vieram os números

A distância de 300 dp, a velocidade de 400 dp por segundo, a espera de 200 ms e os pontos em que uma tela some e a outra aparece são do código aberto do launcher do Android. O terço do caminho e a rapidez da mola foram escolhas deste projeto.

## Movimentos

### Molas

Cada coisa que se move está presa a uma mola, com posição, velocidade e destino. Trocar o destino no meio do caminho não causa salto, porque a velocidade continua a mesma. Por isso dá para fechar uma pasta que ainda está abrindo.

As molas chegam sem balançar. As exceções são as opções, ao abrir, e a troca de ordem, que passam um pouco do ponto e voltam. Com as animações do celular desligadas, tudo vai direto para o fim.

### Pastas

1. A linha da pasta sobe e vira o cabeçalho.
2. Os outros itens somem.
3. Só então os aplicativos aparecem, saindo do lugar da pasta.

Ao fechar, é o contrário. Uma linha que ainda está surgindo ignora toques, para dois toques seguidos em uma pasta não abrirem um aplicativo sem querer.

### Mudar a ordem

Segurar um item mostra as opções. Se o dedo continuar arrastando, elas somem e o item acompanha. Os vizinhos abrem espaço, e a nova ordem é guardada ao soltar. Vale para os aplicativos e as pastas do início, mas não para os aplicativos de dentro de uma pasta.

### Faixa de letras

Só mostra as letras que existem na lista. Números e símbolos ficam em `#`. Com o dedo nela, a letra aparece grande no alto, a lista vai para os aplicativos dela e os outros escurecem. O celular vibra de leve a cada letra, se a vibração ao toque estiver ligada. Se as letras não couberem, elas ficam mais próximas.

### Abrir um aplicativo

O launcher diz ao Android de qual ícone a janela deve crescer. Quem desenha esse movimento é o próprio Android, e alguns fabricantes usam outro. A volta para dentro do ícone não é possível para um launcher comum em todos os celulares, então só o início se move, terminando de chegar.

## Aplicativos recentes

Quem mostra os recentes é sempre o launcher que veio no celular, mesmo com outro em uso. Um launcher comum não pode trocar nem redesenhar essa tela. O que este pode fazer é não atrapalhar, e orientar quando ela trava.

### O que foi corrigido na 1.3.1

Até a 1.3, o manifesto tinha `excludeFromRecents="true"`. Com essa marca na tela de cima, [desde 2023](https://github.com/LawnchairLauncher/lawnchair/commit/94a0a58b3767dc94659ad6dee8d04e5c574d17cc) o Android procura outro aplicativo visível por baixo e trata aquele como o atual. Se a lista interna dele estiver desatualizada, ele escolhe um aplicativo que nem está mais na tela.

O Google registrou e contornou esse engano em [novembro de 2024](https://github.com/LawnchairLauncher/lawnchair/commit/9eb6ed8879705dd35b72290591566081cfd51442) e em [março de 2025](https://github.com/LawnchairLauncher/lawnchair/commit/07cd067dafa30c274fdc499194202662808057b4), quando anotou que ele aparece mais justamente com a tela de cima excluída dos recentes. Não há como saber daqui se o launcher de fábrica de cada celular já tem esses consertos.

A marca foi retirada. Ela não fazia falta: o Android já deixa a tela inicial padrão fora dos recentes.

### A faixa de gestos

O Android reserva uma faixa na borda de baixo da tela para os gestos de início e de recentes. Os toques que começam nela não movem mais a tela do launcher, para os dois não reagirem ao mesmo gesto. O tamanho vem do próprio sistema, em `mandatorySystemGestures`.

### Quando o launcher de fábrica trava

Às vezes os recentes param de abrir com qualquer launcher de terceiros. O Google [descreveu um desses casos](https://github.com/LawnchairLauncher/lawnchair/commit/ad3c422f6cf41388ce1221f961d519e3010ba0a8): os pedidos para abrir os recentes ficavam presos em uma fila. Um aplicativo comum não consegue destravá-la.

Segurar o relógio e tocar em "Corrigir recentes" abre uma orientação com um botão para a página do launcher de fábrica, onde fica **Forçar parada**. Reiniciar o celular também costuma resolver.

### O que foi descartado

| Ideia | Motivo |
|---|---|
| Abrir a tela de recentes direto | No código do Android, ela é fechada para outros aplicativos |
| Usar a permissão de acessibilidade | O Google Play Protect pode bloquear, no Brasil, a instalação de aplicativos de fora da loja que pedem essa permissão. Além disso, ela depende do mesmo launcher de fábrica, então não ajuda quando ele trava |

## Opções ao segurar

Segurar um item, no início ou na lista, mostra uma coluna de opções acima dele, ou abaixo se faltar espaço. A primeira da tabela fica sempre junto do dedo. Tocar fora ou voltar fecha. Continuar arrastando um item do início [muda a ordem](#mudar-a-ordem).

| Segurando | Opções |
|---|---|
| Um aplicativo do início | Pôr em pasta, Tirar do início, Trocar ícone, Atualizar, Excluir |
| Um aplicativo da lista | Pôr em pasta, Pôr no início ou Tirar do início, Trocar ícone, Atualizar, Excluir |
| Um aplicativo dentro de uma pasta, também na busca | Tirar da pasta, Trocar ícone, Atualizar, Excluir |
| Uma pasta, no início ou na lista | Trocar ícone, Editar pasta, Pôr no início ou Tirar do início, Desfazer pasta |

**Atualizar** não instala nada sozinho: só a loja pode atualizar um aplicativo. A página abre mesmo que não haja versão nova. Aplicativos que não vieram da loja podem não ser encontrados.

**Excluir** abre a confirmação do próprio Android. Não aparece nos aplicativos de fábrica, porque o Android não permite removê-los.

### O recado

Depois de mudar um aplicativo de lugar ou desfazer uma pasta, um recado diz o que aconteceu e oferece **Voltar atrás** por seis segundos. O mesmo lugar é usado para avisar quando algo não cabe.

No início, o recado fica logo acima da lista. Se houver pouco espaço vazio, ele cobre a data enquanto aparece. Ele fica na mesma vista que a data de propósito: o Android não entrega toques fora da vista de cima, e o botão deixaria de responder.

## Pastas

Todas as pastas aparecem no alto da lista de aplicativos, e cada uma pode ficar também no início, onde ocupa um dos cinco lugares. É a mesma pasta nos dois lugares. Cada uma leva até oito aplicativos, e a quantidade de pastas é livre. Os limites existem para tudo caber na tela sem rolar, já que arrastar abre a lista de aplicativos.

### Como criar

1. Toque no botão ao lado do título "Aplicativos", ou segure um aplicativo, no início ou na lista, e toque em **Pôr em pasta**.
2. Se já houver alguma pasta, escolha uma delas ou **Nova pasta**. Se não houver, a criação abre direto.
3. Escolha o ícone, escreva o nome, marque os aplicativos e toque em **Criar pasta**.

Se o aplicativo segurado estava no início, a pasta nova fica no lugar dele. Se não, ela fica só na lista, e dá para pô-la no início depois.

### Regras

| Regra | Motivo |
|---|---|
| Um aplicativo guardado em uma pasta sai do início e da parte solta da lista | Sem repetição, a lista fica mais curta e há um único lugar para procurar |
| A busca acha todos, inclusive os das pastas | Ninguém precisa lembrar em que pasta algo está |
| Pôr em uma pasta um aplicativo que está em outro lugar o tira de lá | Vem da primeira regra. A tela de criação avisa onde ele está |
| Tirar da pasta pelo início devolve ao início, se houver lugar. Pela lista, devolve só à lista | O aplicativo volta para onde você está olhando, e o recado diz onde ele ficou |
| Desfazer uma pasta não exclui nem espalha os aplicativos | Eles voltam para a lista |
| Uma pasta não pode ficar dentro de outra | Nada fica a mais de dois toques |

### Detalhes

- **Nome:** até 20 caracteres. Sem nome, vira "Pasta", "Pasta 2" e assim por diante.
- **Ordem:** a mesma em que os aplicativos foram marcados. Para mudar, desmarque e marque de novo em "Editar pasta".
- **Ícone:** o contorno de uma pasta, sempre, com um dos 35 desenhos do launcher dentro ou vazio. Cada par é um arquivo próprio (`pasta_*.xml`), para o desenho menor ter o traço da mesma grossura do contorno.
- **Pasta vazia:** continua onde estava, com o convite para adicionar aplicativos, até ser desfeita.
- **Início cheio:** uma pasta criada pelo início só cabe nele se levar um dos cinco itens com ela. Se não levar, fica na lista, e um recado diz isso.
- **Aplicativo desinstalado:** some da pasta. Se for reinstalado antes da próxima mudança no início, volta para o mesmo lugar.

### Em telas baixas

As linhas têm 64 dp. Quando a tela é baixa demais para uma pasta cheia ou para os próximos dias, elas encolhem até 40 dp. Na lista as linhas têm 60 dp e encolhem do mesmo jeito. A conta está em `Medidas.kt`.

## Fundo preto

O launcher pinta o próprio fundo, mas o papel de parede costuma aparecer em outras partes do sistema, como atrás dos aplicativos recentes. O botão "Usar fundo preto" resolve isso com `WallpaperManager`, a função oficial do Android.

- A imagem tem 108 por 240 pontos e é criada na hora.
- Só o fundo da tela inicial é pedido. O da tela de bloqueio não é alterado pelo código.
- O papel de parede anterior é substituído, e o launcher não guarda cópia dele.
- Depois de aplicar, o número que o Android dá ao papel de parede fica anotado. Se ele mudar, o aviso volta. Do Android 8.1 em diante, um fundo preto escolhido por você também pode ser reconhecido, pelas cores.

## Previsão do tempo

### O que aparece

À direita do relógio ficam o desenho do tempo, a temperatura de agora e, na linha da data, a máxima e a mínima de hoje. Tocar ali abre os próximos cinco dias no espaço vazio embaixo da data, com o nome da cidade e o crédito ao Open-Meteo. Tocar de novo, usar o voltar ou sair do início fecha.

| Situação | O que a tela mostra |
|---|---|
| Nenhuma cidade escolhida | Desenho cinza e "Escolher cidade". Tocar abre a escolha |
| Cidade escolhida, ainda sem previsão ou sem conexão | Desenho cinza e "--°" |
| Previsão com mais de três horas | Máxima e mínima de hoje, e "--°" no lugar da temperatura de agora |
| Previsão de dias que já passaram | O mesmo que sem previsão |

Se a tela for baixa, aparecem menos dias, para não cobrir a lista.

### Cores

Só o desenho do tempo tem cor. Relógio, números e textos continuam em branco e cinza.

| Tempo | Desenho |
|---|---|
| Sol | Amarelo claro de manhã (`#FFEC94`, até 11h), amarelo no meio do dia (`#FFD640`, até 16h) e mais escuro no fim da tarde (`#F0A800`, até o pôr do sol) |
| Céu azul com nuvem | Sol na cor da hora atrás de uma nuvem azul (`#5FB6FF`) |
| Nublado | Nuvem toda branca |
| Garoa e chuva | Nuvem branca e pingos azuis (`#5FB6FF`) |
| Raios | Nuvem branca e raio amarelo (`#FFD640`) |
| Neblina e neve | Brancas |
| Noite | Lua azulada (`#C9D4FF`), sozinha ou atrás de uma nuvem branca |

A hora do nascer e do pôr do sol vem da própria previsão, e as contas usam o horário da cidade, não o do celular. Nos próximos dias o sol tem sempre a cor do meio do dia.

Os desenhos estão em `res/drawable/tempo_*.xml` e foram gerados a partir da prévia aprovada.

### Quando busca

- Só com a tela inicial visível: ao aparecer e a cada minuto em que continua visível.
- No máximo uma vez por hora. Depois de uma falha, espera dez minutos para tentar de novo.
- Sem serviço em segundo plano. Com o celular parado, nada é buscado.
- A última previsão que deu certo continua guardada quando uma busca falha.

### O que é enviado

| Pedido | Endereço | O que vai junto |
|---|---|---|
| Previsão | `api.open-meteo.com/v1/forecast` | Latitude e longitude da cidade escolhida, com quatro casas |
| Busca de cidades | `geocoding-api.open-meteo.com/v1/search` | O texto digitado no campo |

O Open-Meteo não pede chave nem cadastro e é gratuito para uso pessoal sem anúncios, até 10.000 pedidos por dia. Os dados usam a licença CC BY 4.0, que exige o crédito na tela. Segundo os [termos do serviço](https://open-meteo.com/en/terms), ele pode registrar o endereço de internet de quem pede.

## Calendário

Abre ao tocar no horário ou na data, no lugar dos itens do início. Tocar de novo, usar o voltar ou tocar no vazio fecha. A semana começa na segunda.

| Marca | Significado |
|---|---|
| Círculo branco | Hoje. Muda sozinho à meia-noite |
| Ponto cheio e número forte | Feriado nacional ou da cidade |
| Ponto vazado | Ponto facultativo ou data comemorativa |
| Contorno | O dia tocado. Se ele tiver uma data, as outras da lista ficam apagadas |

As setas ou um arrasto para o lado trocam de mês, e **Hoje** volta para o mês atual. Embaixo ficam as datas do mês, com o nome e o tipo. Arrastar para cima continua abrindo a lista de aplicativos.

### De onde vêm as datas

Nada é buscado na internet. As que têm dia fixo estão escritas em `Datas.kt`, e as que mudam saem de duas contas:

- **Pela Páscoa:** Carnaval (48 e 47 dias antes), Cinzas, Sexta-feira Santa, Corpus Christi (60 dias depois) e o padroeiro de Londrina (68 dias depois).
- **Pelo segundo domingo do mês:** Dia das Mães, em maio, e Dia dos Pais, em agosto.

Os pontos facultativos são os mais comuns. Cada governo publica os seus todo ano, e alguns podem ser diferentes.

### Feriados da cidade

A cidade é a mesma da previsão do tempo. Por enquanto só Londrina, no Paraná, tem feriados próprios: o padroeiro e o aniversário da cidade. Com outra cidade, ou sem nenhuma, aparecem só as datas nacionais.

## Widgets

Ficam no vazio entre a data e os itens, na largura da tela, um embaixo do outro. Quem não adicionar nenhum continua com o início como era: a dica "Segure aqui para adicionar um widget" some depois do primeiro uso do gesto ou de dez aberturas.

| O que fazer | Como |
|---|---|
| Adicionar | Segurar o espaço vazio, tocar em "Adicionar widget" e escolher |
| Usar | Tocar nele. Arrastar para cima abre a lista de aplicativos, menos em uma parte do widget que rola |
| Mudar | Segurar o widget: cores, tamanho, configurar (se o aplicativo permitir), adicionar outro e remover |

O caminho para adicionar:

1. O launcher confere se há espaço. O widget entra na altura que o aplicativo sugere, ou menor, até o mínimo que ele aceita.
2. O Android pergunta se o launcher pode mostrá-lo. A pergunta não aparece de novo se você permitir sempre.
3. Se o aplicativo tiver uma tela de configuração obrigatória, ela abre. Desistir em qualquer tela cancela tudo.

### Relógio e previsão

São os widgets do próprio launcher. Já vêm no alto do início, e cada um pode ser removido separado: segure e toque em "Remover". Para trazer de volta, use a lista de widgets, onde os removidos aparecem primeiro, no grupo "Início".

- Com um só, ele continua no lugar de sempre. Sem nenhum, os outros widgets sobem.
- Eles não mudam de lugar, tamanho nem cor.
- Sem o relógio, não há como abrir o calendário nem a ajuda dos recentes.
- Sem a previsão, o launcher para de consultar o Open-Meteo. A cidade continua guardada.

### Regras

- **Cor:** entram sem cor. O filtro é aplicado sobre o widget pronto, então vale para qualquer aplicativo.
- **Tamanho:** só a altura muda, em passos de 8 dp, entre o mínimo do aplicativo e o espaço livre. O aplicativo é avisado do tamanho novo quando você termina.
- **Pouco espaço:** com mais itens ou avisos no início, todos encolhem um pouco, até o mínimo de cada um. Os que não couberem somem e voltam quando houver lugar. Nada é apagado.
- **Outras telas:** uma pasta, o calendário e os próximos dias tomam o lugar deles enquanto estão abertos.
- **Remover:** dá para voltar atrás por seis segundos. O Android só apaga o widget quando você sai do início.
- **Depois de uma falha do launcher:** eles ficam desligados, para um widget com defeito não impedir o uso do celular. Segure o espaço vazio e toque em "Ligar os widgets".

O desenho e os dados de cada widget são do aplicativo que o criou. O launcher só pede as atualizações com a tela inicial à mostra.

## O que fica salvo

Em `SharedPreferences`, no arquivo `inicio`:

| Nome | Conteúdo |
|---|---|
| `favoritos` | Os itens do início, um por linha, na ordem em que aparecem: a chave de um aplicativo ou o código de uma pasta, como `pasta:1` |
| `pastas` | Todas as pastas, no início ou só na lista, uma por linha: código, nome e chaves dos aplicativos, separados por tabulação |
| `conhece_gesto` | Se o gesto de arrastar já foi usado |
| `dispensou_fundo` | Se o aviso do fundo preto foi dispensado |
| `fundo_aplicado` | Número do papel de parede preto aplicado |
| `desenho:<chave>` | Desenho escolhido para um aplicativo ou, com o código no lugar da chave, para ficar dentro de uma pasta. Ausente quando é o automático |
| `widgets` | Os widgets do início, um por linha: número dado pelo Android, altura e se tem cor |
| `sem_relogio` e `sem_previsao` | Se o relógio e a previsão foram removidos |
| `widget_pendente` | O widget que espera a sua resposta em outra tela |
| `widgets_desligados` | Se os widgets estão desligados depois de uma falha |
| `dicas_de_widget` | Quantas vezes a dica ainda aparece |
| `cidade` | Nome, estado e país, latitude e longitude da cidade da previsão |
| `previsao` | A última resposta do Open-Meteo que deu certo, como veio |
| `previsao_em` | Quando essa resposta chegou |
| `previsao_tentada` | Quando foi a última tentativa, mesmo sem sucesso |

O nome `favoritos` vem das versões sem pastas. Ele foi mantido para quem atualiza encontrar o início como estava. O que estiver repetido ou estragado é ignorado na leitura.

Um aplicativo desinstalado some do início e das pastas, mas continua anotado. Ele é descartado na próxima mudança no início.

## Visual

As cores ficam em `res/values/cores.xml`:

| Nome | Valor | Uso |
|---|---|---|
| `fundo` | `#000000` | Todas as telas |
| `texto` | `#FFFFFF` | Relógio, nomes e desenhos |
| `texto_suave` | `#ADADAD` | Data, avisos e textos de apoio |
| `barra` | `#1C1C1C` | Fundo das opções, do painel de pastas, do recado, do campo de busca e do item segurado |
| `sombra` | `#000000` | Escurece a tela atrás das opções, a 72% |
| `toque` | preto a 40% | Por cima do que está sendo tocado |
| `toque_opcao` | branco a 10% | O mesmo, dentro das opções |
| `borda` | branco a 16% | Contorno das opções, do painel, do recado e do campo de busca |
| `borda_ativa` | branco a 45% | Contorno dos campos de texto e da marca vazia, na criação de pasta |

As cores dos desenhos do tempo estão em [Previsão do tempo](#cores). São as únicas cores do launcher fora o preto, o branco e o cinza.

- **Fonte:** Manrope, em um único arquivo com peso variável. O relógio usa peso 300, os textos 400 e os títulos 500.
- **Desenhos:** vetores em uma área de 24 por 24, com linha de 1,6 e pontas arredondadas.
- **Margem lateral:** 32 dp em todas as telas. As listas começam 4 dp antes, porque todo ícone tem uma borda vazia, e assim o traço fica alinhado com os textos.
- **Tamanho dos ícones:** em `res/values/medidas.xml`.

## Desempenho

- Nenhum serviço em segundo plano.
- A previsão é buscada no máximo uma vez por hora, só com a tela inicial visível. Cada resposta tem poucos quilobytes.
- O relógio recebe o aviso de minuto do próprio Android, e só com a tela inicial visível.
- A lista e os ícones ficam na memória depois da primeira carga.
- Abrir uma pasta não carrega nada: os ícones dela são os mesmos que o início já usa.
- A lista não se monta de novo quando uma pasta abre: só muda a transparência dela.
- Conversão, leitura de arquivos e consulta de aplicativos acontecem fora da linha principal.
- Os ícones são convertidos uma vez só, na primeira abertura depois de instalar ou atualizar o launcher. A lista aparece antes, e os ícones entram em seguida.
- As imagens dos ícones ocupam cerca de 6 MB de memória a cada 100 aplicativos, 28% menos que na 1.4.
- Os movimentos só mudam posição, tamanho e transparência, que a placa de vídeo aplica sem montar a tela de novo. Com tudo parado, nada roda.
- Não há desfoque em nenhuma tela.
- Cada widget ocupa memória e se atualiza no ritmo do aplicativo dele. Fora da tela inicial, o launcher para de receber as atualizações.

Parte da experiência não depende deste código. A tela de aplicativos recentes e as animações de abrir e fechar costumam pertencer ao launcher de fábrica, e o comportamento varia conforme a marca.

## Permissões e privacidade

São quatro permissões. As três primeiras são liberadas na instalação, sem pergunta, e nenhuma dá acesso a dados pessoais.

| Permissão | Para que serve |
|---|---|
| `INTERNET` | Buscar a previsão do tempo e as cidades no Open-Meteo |
| `SET_WALLPAPER` | Botão "Usar fundo preto" |
| `REQUEST_DELETE_PACKAGES` | Abrir a confirmação de exclusão. Não permite excluir sem você confirmar |
| `BIND_APPWIDGET` | Mostrar widgets sem perguntar. O Android não a concede a launchers instalados à parte, então ele pergunta a cada widget, até você permitir sempre |

- A internet só é usada para os dois pedidos descritos em [O que é enviado](#o-que-é-enviado). Nenhum outro dado sai do celular. Os widgets são dos aplicativos deles, que usam a internet por conta própria.
- A localização do celular não é usada: a cidade é a que você digita.
- A lista de aplicativos instalados é lida, usada na tela e não é gravada. Ficam no celular apenas os ícones convertidos, cujos nomes de arquivo identificam o aplicativo.
- `allowBackup` está ligado: se a cópia de segurança do Android estiver ativa, os itens do início, as pastas e os ícones escolhidos podem ir junto. Para impedir, troque para `false` no `AndroidManifest.xml`.

## Geração do instalador

| Item | Versão |
|---|---|
| Android mínimo | 8.0 (API 26) |
| Android alvo | 15 (API 35) |
| Kotlin | 2.0.21 |
| Plugin do Android para Gradle | 8.7.3 |
| Gradle | 8.9 |
| Java | 17 ou mais novo |

```
./gradlew assembleDebug
```

### Chave de assinatura

O Android só atualiza um aplicativo por cima de outro se os dois tiverem a mesma assinatura. Os instaladores deste repositório usam uma chave de testes que **não está aqui de propósito**: o repositório é público, e quem tivesse a chave poderia criar uma falsa atualização.

- **Com a chave:** copie `debug.keystore` para a pasta `app`. O arquivo está no `inicio-projeto.zip` entregue junto com cada versão, e o `.gitignore` impede que ele seja enviado por engano.
- **Sem a chave:** o Android Studio usa a do seu computador. O instalador funciona, mas é preciso desinstalar o anterior, e o início e as pastas se perdem.

Para publicar em uma loja, crie uma chave própria e guarde-a em lugar seguro.

### Testes

```
./gradlew test
```

Roda os testes de `app/src/test`, sem precisar de um celular: `GavetaTest`, do arrasto, `FluidezTest`, dos movimentos e da faixa de letras, `TempoTest`, da previsão, `DatasTest`, do calendário, `WidgetsTest`, das regras dos widgets, `LogotipoTest`, da conversão dos ícones, `PastasTest`, das regras das pastas, e `TelasTest`, que confere se alguma tela voltou a cortar um ícone, esticar uma imagem ou perder toques. Eles usam JUnit, que não vai para o instalador.

### Linha de comando e chamadas montadas na hora

O Android não executa um tipo de instrução que os compiladores novos geram, a `invokedynamic`. O Android Studio a traduz ao montar o instalador. A ferramenta de linha de comando usada nos instaladores deste repositório não traduz, e foi isso que fez a 1.7 e a 1.8 fecharem ao abrir: `compareBy` com mais de um critério, da biblioteca do Kotlin, usa essa instrução.

Desde a 1.8.2, a montagem recusa o instalador se restar alguma dessas instruções ou se ele chamar algo que não existe no Android 15 ou no 17.

### Nova versão

1. Aumente `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Se a conversão de ícones mudou, aumente o número em `nomeDoArquivo`.
3. Rode os testes.
4. Gere o instalador e copie para `instaladores`.
5. Atualize o histórico no README e nesta documentação.

## Como fazer mudanças comuns

**Mudar uma cor.** Edite `res/values/cores.xml`. Os ícones convertidos são sempre brancos e não acompanham a cor `texto`.

**Mudar o tamanho dos ícones.** Edite `res/values/medidas.xml`. As telas e as imagens mudam juntas. O espaço vazio em volta do ícone também muda, então confira o alinhamento com os textos.

**Adicionar um desenho.** Crie `res/drawable/desenho_nome.xml` copiando um existente e acrescente uma linha em `Desenho.kt`. Não mude o código dos desenhos que já existem, porque é ele que fica salvo.

**Mudar os limites do início e das pastas.** Altere `MAXIMO` em `Arrumacao` e em `Pasta`, no arquivo `Pastas.kt`, e os textos `cheio` e `pasta_criada_na_lista` em `res/values/textos.xml`. A tela inicial não rola, então confira se cabe.

**Mudar os itens iniciais.** Altere `FAVORITOS_INICIAIS` no fim de `MainActivity.kt`. Só vale para quem ainda não abriu o aplicativo.

**Mudar as opções.** Cada opção é uma linha em `abrirOpcoes`, na `MainActivity.kt`: desenho, texto e o que ela faz. A ordem é da mais para a menos usada, e um `null` vira um traço que separa.

**Mudar a rapidez dos movimentos.** Cada chamada de `movimento.ir` traz o tempo em segundos e, se houver, o freio: com 1 chega sem passar, com menos passa um pouco e volta.

**Mudar o jeito do arrasto.** A distância e a velocidade mínima ficam no fim de `Transicao.kt`. A rapidez com que a tela termina o movimento é `TEMPO`, no fim de `Gaveta.kt`: quanto menor, mais rápido.

**Acrescentar um feriado ou outra cidade.** As datas estão em `datasDoAno`, em `Datas.kt`. Para outra cidade, acrescente a lista dela ao lado da de Londrina. Rode os testes: `DatasTest` confere os feriados nacionais e as datas que mudam de ano para ano.

**Acrescentar um desenho.** Crie `desenho_nome.xml` e `pasta_nome.xml` em `res/drawable`, copiando um par que já existe, e ponha uma linha em `Desenho.kt`. O teste `oIconeDaPastaMostraSempreAPasta` confere se os dois combinam e quantos são.

**Reconhecer mais um tipo de aplicativo.** Acrescente o desenho e o chamado correspondente em `TIPOS`, no fim de `Catalogo.kt`.

## Limitações conhecidas

- Funciona só com o celular em pé.
- Não aceita papel de parede.
- Os widgets ocupam sempre a largura toda, não ficam lado a lado e não mudam de ordem. Para mudar a ordem, remova e adicione de novo.
- Em telas baixas pode não haver espaço para widgets com cinco itens no início.
- Só aparecem widgets do perfil pessoal, não do perfil de trabalho.
- Mudar o tamanho de um widget exige arrastar com o dedo.
- Não mostra avisos de mensagens não lidas.
- Se o aplicativo só traz um ícone pequeno, o contorno sai firme, mas os detalhes que não existem na imagem original não têm como aparecer.
- Fotos e ícones em que o desenho vai até a beirada aparecem inteiros, em tons de cinza, e não como símbolo branco.
- Mudar a ordem do início exige arrastar com o dedo. Com o leitor de tela, não há outro jeito.
- A faixa de letras não é lida pelo leitor de tela. A busca faz o mesmo papel.
- O movimento de abrir um aplicativo depende do fabricante, e o de voltar para dentro do ícone não está disponível.
- Antes do Android 11, o campo de busca muda de lugar de uma vez quando o teclado abre.
- "Atualizar" abre a loja mesmo quando não há versão nova: o Android não informa isso a outros aplicativos.
- O painel de atalhos e a tela de recentes pertencem ao sistema e não podem ser redesenhados.
- Se o launcher de fábrica travar, os recentes não abrem até ele ser parado ou o celular reiniciar.
- Aplicativos do perfil de trabalho aparecem sem marca que os diferencie.
- Os textos existem só em português.
- O calendário só tem os feriados municipais de Londrina, não mostra os estaduais e não deixa anotar datas próprias.
- A previsão usa sempre graus Celsius.
- A cidade é escolhida pelo nome; não há como usar a localização do celular.
- Sem internet, a previsão para de ser atualizada e, depois de três horas, mostra só a máxima e a mínima.

## O que foi testado

| Item | Situação |
|---|---|
| Compilação e assinatura de cada versão | Feito |
| Contas dos logotipos | 22 testes automáticos, um deles com 60 formas sorteadas em três tamanhos, conferindo que nenhum pedaço se perde |
| Telas que cortam ou esticam ícones, ou perdem toques, e ícones de pasta sem o contorno | 11 testes automáticos |
| Conversão de logotipos reais | Código do instalador testado em computador, com um Android simulado: 301 logotipos em cinco formatos de ícone. Nenhum dos 1.505 saiu cortado |
| Carregamento da lista e dos ícones | Código do instalador testado em computador, com um Android simulado, em 7 situações |
| Logotipos da 1.4.1 em celular | Ainda não confirmados |
| Regras das pastas | 31 testes automáticos |
| Contas dos movimentos, das letras e do lugar das opções | 15 testes automáticos |
| Movimentos ligados às telas | Código do instalador testado em computador, no celular simulado, quadro a quadro, em 16 situações: resposta ao toque, pasta interrompida no meio, nomes que não se cruzam, ordem, letras, busca, teclado, animações desligadas, telas pequenas e 60 sequências de toques sorteadas |
| Movimentos da 1.6 em celular | Ainda não confirmados |
| Pastas ligadas às telas | Código do instalador testado em computador, em um celular simulado que monta as telas do próprio aplicativo e recebe toques, em 32 situações: criar, editar, desfazer, voltar atrás, limites, aplicativo desinstalado, atualização vinda da 1.4.1 e seis tamanhos de tela |
| Textos cortados ou espremidos | Procurados em todas as telas, em sete combinações de tamanho de tela e de letra. Só a data ganha reticências, nas telas estreitas ou com letra grande |
| Pastas na lista | Código do instalador testado em computador, no celular simulado, em 20 situações: caminho da pasta quadro a quadro, todos os jeitos de fechar, interrupção no meio, criação com ícone, busca, faixa de letras, muitas pastas, aplicativo desinstalado e cinco tamanhos de tela |
| Datas do calendário | 7 testes automáticos: Páscoa de 1900 a 2199, feriados nacionais, datas móveis de 2026 e 2027, Londrina e outras cidades |
| Calendário ligado às telas | Código do instalador testado em computador, no celular simulado, em 16 situações: três anos de meses, um por um, toques seguidos, arrasto, troca de cidade, previsão e pasta abertas, seis tamanhos de tela e 40 sequências de toques sorteadas |
| Calendário da 1.8 em celular | Ainda não confirmado |
| Regras dos widgets | 14 testes automáticos |
| Widgets ligados às telas | Código do instalador testado em computador, no celular simulado, com widgets de mentira, em 14 situações: autorização, configuração, recusa, encerramento no meio, cores, tamanho, falta de espaço, aplicativo desinstalado, serviço fora do ar e seis tamanhos de tela |
| Remover e trazer de volta o relógio e a previsão | Código do instalador testado em computador, no celular simulado, em 5 situações, uma delas em tela pequena |
| Widgets de verdade em celular | Um confirmado, o do Claude, em um celular com Android 17 |
| Tela de socorro | Confirmada em um celular com Android 17: foi ela que trouxe o erro da 1.8 |
| Pastas da 1.5 e da 1.7 em celular | Ainda não confirmadas |
| Contas do arrasto | 26 testes automáticos, um deles com 3.000 sequências sorteadas |
| Arrasto ligado às telas | Código do instalador testado em computador, com um Android simulado, em 21 situações |
| Arrasto da 1.3.1 em celular | Ainda não confirmado |
| Correção dos recentes | Causa encontrada no código do Android. Ainda não confirmada em celular |
| Regra da busca | Testada em computador, com cinco nomes |
| Tela inicial da 1.1 | Aberta em um celular real |
| Tela inicial da 1.2 | Ainda não confirmada em celular |
| Arrasto da 1.3 | Usado em um celular real: funcionava, mas aos saltos. Refeito na 1.3.1 |
| Opções, exclusão e fundo preto | Ainda não confirmados em celular |
| Lista e troca de ícone | Ainda não confirmadas em celular |
| Regras da previsão | 22 testes automáticos: leitura da resposta, cores por hora, horário da cidade, troca de dia, previsão antiga e busca de cidades |
| Busca da previsão ligada ao aplicativo | Código do instalador testado em computador, com um Android e um Open-Meteo simulados, em 8 situações |
| Resposta real do Open-Meteo | Não foi possível acessar o serviço a partir do computador de testes. Os testes seguem o formato da documentação dele |
| Previsão na tela, em celular | Ainda não confirmada |
| Geração pelo Android Studio | Ainda não testada |

Os testes automáticos estão em `app/src/test`. Os demais testes de computador foram feitos à parte.

## Histórico de versões

### 1.10

- O relógio e a previsão podem ser removidos, cada um separado, e trazidos de volta pela lista de widgets
- A ajuda dos recentes passou para as opções do relógio
- O widget segurado não aparece mais com uma sombra dupla

### 1.9

- Widgets de outros aplicativos no início
- Sem cor ou com as cores originais, com altura ajustável
- Depois de uma falha do launcher, os widgets ficam desligados até você ligar de novo

### 1.8.2

- Correção da falha que fechava o launcher ao abrir, na 1.7 e na 1.8
- A montagem do instalador recusa o que causou a falha

### 1.8.1

- Tela de socorro: se o launcher falhar, ela mostra o erro e a lista de aplicativos

### 1.8

- Calendário ao tocar no horário ou na data, no lugar dos itens do início
- Hoje em um círculo branco, com a semana começando na segunda
- Feriados nacionais, os de Londrina, pontos facultativos e datas comemorativas, calculados para qualquer ano sem internet
- Troca de mês pelas setas ou arrastando para o lado

### 1.7

- Pastas também na lista de aplicativos, no alto e em ordem alfabética, com um botão para criar
- Quem está em uma pasta sai da parte solta da lista. As pastas que já existiam no início aparecem na lista também
- Cada pasta pode ficar só na lista ou também no início
- Ícone próprio para cada pasta: o desenho escolhido fica dentro do contorno, que nunca some. Quem já tinha trocado o ícone de uma pasta mantém o desenho, agora dentro dela
- Onze desenhos novos, também para os aplicativos: casa, coração, fone, jornal, mala, microfone, ônibus, talheres, tarefas, arquivo e vídeo
- A busca acha as pastas e diz em qual cada aplicativo está
- Símbolo das pastas na faixa de letras

### 1.6

- Tudo o que pode ser tocado responde assim que o dedo encosta
- Pastas abrem e fecham em um movimento contínuo, que pode mudar de rumo no meio
- Aplicativos abrem a partir do ícone tocado, e o início termina de chegar na volta
- Busca embaixo, perto do polegar, com o melhor resultado junto do campo
- Faixa de letras para percorrer a lista
- Opções em coluna, com letras maiores e a mais usada perto do dedo
- Segurar e arrastar muda a ordem dos itens do início
- Lista com o mesmo tamanho de ícone e de letra do início
- Números do relógio mais próximos

### 1.5

- Pastas na tela inicial, com até oito aplicativos cada uma. Elas abrem no lugar dos itens, sem janela por cima
- Criar, editar, trocar o ícone e desfazer uma pasta, tudo ao segurar um item
- Recado com "Voltar atrás" depois de mudar algo de lugar
- A tela de criação mostra onde cada aplicativo está
- Linhas do início encolhem em telas baixas, para tudo caber
- Seta de voltar da troca de ícone corrigida: o lado esquerdo dela saía cortado desde a 1.0

### 1.4.1

- Logotipos sempre inteiros: o símbolo é medido e cabe com folga
- Corte de 4 dp no lado esquerdo dos ícones corrigido. Ele também atingia 8 dos 24 desenhos do launcher, como telefone e música
- Uma imagem no tamanho exato para cada tela, e prévia da troca de ícone sem borrão
- Ícones pedidos na maior resolução que o aplicativo tiver
- Ícones antigos e com fundo próprio viram símbolo branco sempre que possível
- Clarão da sombra e círculo fraco em volta de alguns ícones removidos
- A lista aparece antes dos ícones na primeira abertura

### 1.4

- Previsão do tempo à direita do relógio: desenho, temperatura de agora, máxima e mínima
- Próximos cinco dias ao tocar na previsão
- Tela para escolher a cidade pelo nome
- Cor só nos desenhos do tempo, que mudam com a hora do dia
- Permissão de internet, usada só para o Open-Meteo

### 1.3.1

- A tela acompanha o dedo ao abrir e fechar a lista e termina na velocidade em que ele a soltou
- Puxar a lista até o topo e continuar volta ao início, sem levantar o dedo
- Marca que confundia os aplicativos recentes retirada do manifesto
- O launcher não reage mais aos gestos que começam na faixa do sistema
- Orientação para destravar os recentes, ao segurar o relógio
- Primeiros testes automáticos

### 1.3

- Barrinha ao segurar um aplicativo, com início, trocar ícone, atualizar e excluir
- Arrastar para cima abre a lista de aplicativos, e para baixo volta
- Campo de busca removido do início e mantido na lista
- O teclado não abre mais sozinho na lista
- Botão "Usar fundo preto"
- Duas permissões novas

### 1.2

- Círculo em volta dos ícones removido em todas as telas
- Desenhos maiores e alinhados com o texto
- Linhas dos favoritos mais próximas
- Desenho escolhido marcado por um traço embaixo
- Ícones sem símbolo claro com cantos arredondados, em vez de círculo
- Ponta do balão de mensagens corrigida

### 1.1

- Fundo preto absoluto e textos em branco puro
- Ícones brancos sobre círculo translúcido
- Separação automática do símbolo, em `Traco.kt`

### 1.0

- Tela inicial com relógio, data e cinco favoritos
- Busca sem diferenciar acentos
- Troca de ícone com 24 desenhos
- Padronização e armazenamento dos ícones
