# Documentação do Início

Referente à versão 1.4.1.

## Sumário

1. [Objetivo e decisões](#objetivo-e-decisões)
2. [As telas](#as-telas)
3. [Como o Android reconhece o launcher](#como-o-android-reconhece-o-launcher)
4. [Do celular à tela: o caminho dos dados](#do-celular-à-tela-o-caminho-dos-dados)
5. [Arquivo por arquivo](#arquivo-por-arquivo)
6. [Padronização dos ícones](#padronização-dos-ícones)
7. [Busca](#busca)
8. [Gesto de arrastar](#gesto-de-arrastar)
9. [Aplicativos recentes](#aplicativos-recentes)
10. [Opções do aplicativo](#opções-do-aplicativo)
11. [Fundo preto](#fundo-preto)
12. [Previsão do tempo](#previsão-do-tempo)
13. [O que fica salvo](#o-que-fica-salvo)
14. [Visual](#visual)
15. [Desempenho](#desempenho)
16. [Permissões e privacidade](#permissões-e-privacidade)
17. [Geração do instalador](#geração-do-instalador)
18. [Como fazer mudanças comuns](#como-fazer-mudanças-comuns)
19. [Limitações conhecidas](#limitações-conhecidas)
20. [O que foi testado](#o-que-foi-testado)
21. [Histórico de versões](#histórico-de-versões)

## Objetivo e decisões

O objetivo é reduzir distração: poucos aplicativos à vista, sem cores disputando atenção, e um passo a mais para abrir o que não é essencial. A segunda exigência é não deixar o celular mais lento.

| Decisão | Motivo |
|---|---|
| Kotlin com os componentes do próprio Android | Um launcher conversa o tempo todo com o sistema. Sem bibliotecas, o instalador fica pequeno e abre rápido |
| Uma só `Activity` para todas as telas | A troca é imediata, sem criar nem destruir telas |
| Um único movimento, entre o início e a lista | A tela responde ao dedo, com pouco trabalho para o celular. O resto troca de uma vez |
| Fundo preto puro | Em telas OLED, pontos pretos ficam apagados |
| No máximo cinco favoritos | O limite faz parte da proposta: o resto fica na lista de aplicativos |
| Internet só para a previsão do tempo | O launcher fala com um único serviço, o Open-Meteo, e só envia a cidade digitada. Não usa a localização do celular |

## As telas

### Início

Mostra hora, data, a [previsão do tempo](#previsão-do-tempo) e até cinco favoritos. Arrastar para cima abre a lista de aplicativos. Segurar o relógio abre a ajuda dos [aplicativos recentes](#aplicativos-recentes).

Três avisos podem aparecer embaixo dos favoritos:

| Aviso | Quando aparece |
|---|---|
| Usar como tela inicial | Enquanto o launcher não for o padrão |
| Usar fundo preto | Depois de virar padrão, se o papel de parede não for preto. O × dispensa de vez |
| Arraste para cima para ver os aplicativos | Até o gesto ser usado pela primeira vez. Com o leitor de tela ligado, fica sempre, e pode ser tocado |

Na primeira abertura, os favoritos são escolhidos automaticamente: telefone, mensagens, agenda, câmera e música. Os que não forem encontrados ficam de fora.

### Lista de aplicativos

Mostra todos os aplicativos em ordem alfabética. O teclado só abre ao tocar no campo de busca, para a lista aparecer inteira. A lista é filtrada a cada letra, e confirmar no teclado abre o primeiro resultado. No código, esta tela se chama `BUSCA`.

### Trocar ícone

Abre pela barrinha de opções. Permite escolher um entre 24 desenhos ou voltar ao ícone automático. A escolha só vale depois de tocar em "Usar este ícone".

### Escolher a cidade

Abre ao tocar no tempo antes de haver uma cidade, ou no nome da cidade embaixo dos próximos dias. Tem o mesmo jeito da lista de aplicativos: seta de voltar, campo de busca e resultados com o nome e o estado. A busca acontece quando você para de digitar, a partir de duas letras. Tocar em uma cidade volta ao início, que já começa a buscar a previsão. No código, esta tela se chama `CIDADE`.

### Navegação

| Situação | Resultado |
|---|---|
| Arrastar para cima no início | Abre a lista |
| Puxar a lista para baixo | Rola até o topo e, continuando, vai para o início |
| Voltar com a barrinha aberta | Só fecha a barrinha |
| Voltar na troca de ícone | Volta para a tela de onde ela foi aberta |
| Voltar na lista | Vai para o início |
| Voltar no início | Nada acontece, se for a tela inicial padrão |
| Botão ou gesto de início | Vai para o início |
| Sair para outro aplicativo | A tela volta para o início e a busca é limpa |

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
    M->>M: desenha favoritos e lista
    opt faltam ícones: primeira abertura ou aplicativo novo
        C->>V: converte os favoritos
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
| `receberApps` | Recebe a lista e define os favoritos na primeira vez |
| `filtrar` | Aplica a busca |
| `dispatchTouchEvent` | Vê os toques antes das telas e os oferece à `Transicao` |
| `aoPararTransicao` | Limpa a busca e atualiza os avisos, depois que o movimento termina |
| `abrirOpcoes`, `fecharOpcoes` | Barrinha de opções |
| `alternarFavorito`, `atualizar`, `excluir` | Ações da barrinha |
| `trocarIcone`, `escolherDesenho` | Tela de troca |
| `atualizarAvisos` | Decide quais avisos aparecem no início |
| `desenharIcone` | Decide qual imagem mostrar para um aplicativo |
| `ajustarBordas` | Reserva espaço para as barras do sistema e o teclado |
| `ehPadrao`, `pedirParaSerPadrao` | Situação de tela inicial padrão |

`ListaDeApps` e `GradeDeDesenhos` são os adaptadores da lista e da grade. Os dois reaproveitam as linhas que saem da tela.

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

Lista os 24 desenhos. Cada um tem um código, usado para salvar, o arquivo da imagem e um nome, lido em voz alta pelo leitor de tela.

### `Preferencias.kt`

Lê e grava os favoritos e os ícones trocados. O limite de cinco favoritos está em `MAXIMO_DE_FAVORITOS`.

### `Modelo.kt`

- `App`: um aplicativo com nome, imagem e identificação;
- `simplificar`: tira acentos e maiúsculas;
- `notaDaBusca`: ordena os resultados.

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

Dentro de cada grupo, vale a ordem alfabética.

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

Segurar o relógio abre uma orientação com um botão para a página do launcher de fábrica, onde fica **Forçar parada**. Reiniciar o celular também costuma resolver.

### O que foi descartado

| Ideia | Motivo |
|---|---|
| Abrir a tela de recentes direto | No código do Android, ela é fechada para outros aplicativos |
| Usar a permissão de acessibilidade | O Google Play Protect pode bloquear, no Brasil, a instalação de aplicativos de fora da loja que pedem essa permissão. Além disso, ela depende do mesmo launcher de fábrica, então não ajuda quando ele trava |

## Opções do aplicativo

Segurar um aplicativo, no início ou na lista, mostra uma barrinha acima dele, ou abaixo se faltar espaço. Tocar fora ou voltar fecha.

| Opção | O que faz |
|---|---|
| Pôr no início / Tirar do início | Muda os favoritos na hora |
| Trocar ícone | Abre a tela de troca |
| Atualizar | Abre a página do aplicativo na loja |
| Excluir | Abre a confirmação do próprio Android |

**Atualizar** não instala nada sozinho: só a loja pode atualizar um aplicativo. A página abre mesmo que não haja versão nova. Aplicativos que não vieram da loja podem não ser encontrados.

**Excluir** não aparece nos aplicativos de fábrica, porque o Android não permite removê-los.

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

Se a tela for baixa, aparecem menos dias, para não cobrir os favoritos.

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

## O que fica salvo

Em `SharedPreferences`, no arquivo `inicio`:

| Nome | Conteúdo |
|---|---|
| `favoritos` | Chaves dos favoritos, uma por linha, na ordem em que aparecem |
| `conhece_gesto` | Se o gesto de arrastar já foi usado |
| `dispensou_fundo` | Se o aviso do fundo preto foi dispensado |
| `fundo_aplicado` | Número do papel de parede preto aplicado |
| `desenho:<chave>` | Código do desenho escolhido; ausente quando é o automático |
| `cidade` | Nome, estado e país, latitude e longitude da cidade da previsão |
| `previsao` | A última resposta do Open-Meteo que deu certo, como veio |
| `previsao_em` | Quando essa resposta chegou |
| `previsao_tentada` | Quando foi a última tentativa, mesmo sem sucesso |

Um favorito desinstalado some do início, mas continua anotado. Ele é descartado na próxima vez que os favoritos forem alterados.

## Visual

As cores ficam em `res/values/cores.xml`:

| Nome | Valor | Uso |
|---|---|---|
| `fundo` | `#000000` | Todas as telas |
| `texto` | `#FFFFFF` | Relógio, nomes e desenhos |
| `texto_suave` | `#ADADAD` | Data, avisos e textos de apoio |
| `barra` | `#1C1C1C` | Fundo da barrinha de opções |
| `sombra` | preto a 50% | Escurece a tela atrás da barrinha |
| `borda` | branco a 30% | Contorno da barrinha |
| `borda_ativa` | branco a 45% | Contorno do campo na tela de busca |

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
- Conversão, leitura de arquivos e consulta de aplicativos acontecem fora da linha principal.
- Os ícones são convertidos uma vez só, na primeira abertura depois de instalar ou atualizar o launcher. A lista aparece antes, e os ícones entram em seguida.
- As imagens dos ícones ocupam cerca de 6 MB de memória a cada 100 aplicativos, 28% menos que na 1.4.
- O movimento entre o início e a lista só acontece com o dedo na tela e por uma fração de segundo depois.

Parte da experiência não depende deste código. A tela de aplicativos recentes e as animações de abrir e fechar costumam pertencer ao launcher de fábrica, e o comportamento varia conforme a marca.

## Permissões e privacidade

Desde a 1.4 há três permissões. As três são liberadas na instalação, sem pergunta, e nenhuma dá acesso a dados pessoais.

| Permissão | Para que serve |
|---|---|
| `INTERNET` | Buscar a previsão do tempo e as cidades no Open-Meteo |
| `SET_WALLPAPER` | Botão "Usar fundo preto" |
| `REQUEST_DELETE_PACKAGES` | Abrir a confirmação de exclusão. Não permite excluir sem você confirmar |

- A internet só é usada para os dois pedidos descritos em [O que é enviado](#o-que-é-enviado). Nenhum outro dado sai do celular.
- A localização do celular não é usada: a cidade é a que você digita.
- A lista de aplicativos instalados é lida, usada na tela e não é gravada. Ficam no celular apenas os ícones convertidos, cujos nomes de arquivo identificam o aplicativo.
- `allowBackup` está ligado: se a cópia de segurança do Android estiver ativa, os favoritos e ícones escolhidos podem ir junto. Para impedir, troque para `false` no `AndroidManifest.xml`.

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
- **Sem a chave:** o Android Studio usa a do seu computador. O instalador funciona, mas é preciso desinstalar o anterior, e os favoritos se perdem.

Para publicar em uma loja, crie uma chave própria e guarde-a em lugar seguro.

### Testes

```
./gradlew test
```

Roda os testes de `app/src/test`, sem precisar de um celular: `GavetaTest`, do arrasto, `TempoTest`, da previsão, `LogotipoTest`, da conversão dos ícones, e `TelasTest`, que confere se alguma tela voltou a cortar ou esticar um ícone. Eles usam JUnit, que não vai para o instalador.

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

**Mudar o limite de favoritos.** Altere `MAXIMO_DE_FAVORITOS` em `Preferencias.kt` e o texto `cheio` em `res/values/textos.xml`. A tela inicial não rola, então confira se cabe.

**Mudar os favoritos iniciais.** Altere `FAVORITOS_INICIAIS` no fim de `MainActivity.kt`. Só vale para quem ainda não abriu o aplicativo.

**Mudar o jeito do arrasto.** A distância e a velocidade mínima ficam no fim de `Transicao.kt`. A rapidez com que a tela termina o movimento é `RAPIDEZ`, no fim de `Gaveta.kt`: quanto maior, mais rápido.

**Reconhecer mais um tipo de aplicativo.** Acrescente o desenho e o chamado correspondente em `TIPOS`, no fim de `Catalogo.kt`.

## Limitações conhecidas

- Funciona só com o celular em pé.
- Não aceita pastas, miniaplicativos nem papel de parede.
- Não mostra avisos de mensagens não lidas.
- Se o aplicativo só traz um ícone pequeno, o contorno sai firme, mas os detalhes que não existem na imagem original não têm como aparecer.
- Fotos e ícones em que o desenho vai até a beirada aparecem inteiros, em tons de cinza, e não como símbolo branco.
- Não permite reordenar os favoritos: um novo entra sempre no fim.
- "Atualizar" abre a loja mesmo quando não há versão nova: o Android não informa isso a outros aplicativos.
- O painel de atalhos e a tela de recentes pertencem ao sistema e não podem ser redesenhados.
- Se o launcher de fábrica travar, os recentes não abrem até ele ser parado ou o celular reiniciar.
- Aplicativos do perfil de trabalho aparecem sem marca que os diferencie.
- Em telas muito baixas, os cinco favoritos podem não caber.
- Os textos existem só em português.
- A previsão usa sempre graus Celsius.
- A cidade é escolhida pelo nome; não há como usar a localização do celular.
- Sem internet, a previsão para de ser atualizada e, depois de três horas, mostra só a máxima e a mínima.

## O que foi testado

| Item | Situação |
|---|---|
| Compilação e assinatura das sete versões | Feito |
| Contas dos logotipos | 22 testes automáticos, um deles com 60 formas sorteadas em três tamanhos, conferindo que nenhum pedaço se perde |
| Telas que cortam ou esticam ícones | 4 testes automáticos |
| Conversão de logotipos reais | Código do instalador testado em computador, com um Android simulado: 301 logotipos em cinco formatos de ícone. Nenhum dos 1.505 saiu cortado |
| Carregamento da lista e dos ícones | Código do instalador testado em computador, com um Android simulado, em 7 situações |
| Logotipos da 1.4.1 em celular | Ainda não confirmados |
| Contas do arrasto | 26 testes automáticos, um deles com 3.000 sequências sorteadas |
| Arrasto ligado às telas | Código do instalador testado em computador, com um Android simulado, em 21 situações |
| Arrasto da 1.3.1 em celular | Ainda não confirmado |
| Correção dos recentes | Causa encontrada no código do Android. Ainda não confirmada em celular |
| Regra da busca | Testada em computador, com cinco nomes |
| Tela inicial da 1.1 | Aberta em um celular real |
| Tela inicial da 1.2 | Ainda não confirmada em celular |
| Arrasto da 1.3 | Usado em um celular real: funcionava, mas aos saltos. Refeito na 1.3.1 |
| Barrinha, exclusão e fundo preto | Ainda não confirmados em celular |
| Lista e troca de ícone | Ainda não confirmadas em celular |
| Regras da previsão | 22 testes automáticos: leitura da resposta, cores por hora, horário da cidade, troca de dia, previsão antiga e busca de cidades |
| Busca da previsão ligada ao aplicativo | Código do instalador testado em computador, com um Android e um Open-Meteo simulados, em 8 situações |
| Resposta real do Open-Meteo | Não foi possível acessar o serviço a partir do computador de testes. Os testes seguem o formato da documentação dele |
| Previsão na tela, em celular | Ainda não confirmada |
| Geração pelo Android Studio | Ainda não testada |

Os testes automáticos estão em `app/src/test`. Os demais testes de computador foram feitos à parte.

## Histórico de versões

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
