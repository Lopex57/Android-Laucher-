# Início

Launcher minimalista para Android, feito para reduzir distração. Substitui a tela inicial do celular por um relógio, a previsão do tempo e até cinco itens, entre aplicativos e pastas, tudo em branco sobre preto. Se você quiser, ele também mostra widgets de outros aplicativos, que entram sem cor. A única cor fica no desenho do tempo. O resto fica a um arrasto de distância.

- Android 8.0 ou mais novo
- Kotlin, sem nenhuma biblioteca externa
- Internet só para a previsão, no [Open-Meteo](https://open-meteo.com), com a cidade que você digita. Sem acesso à localização, contatos ou arquivos
- Instalador com cerca de 400 KB

Para os detalhes de cada parte, veja a [documentação completa](docs/DOCUMENTACAO.md).

## Como usar

| O que fazer | Como |
|---|---|
| Abrir um aplicativo ou uma pasta, no início ou na lista | Tocar |
| Fechar a pasta | Tocar na seta, no espaço vazio, ou usar o voltar |
| Ver todos os aplicativos | Arrastar para cima no início |
| Voltar ao início | Puxar a lista para baixo |
| Ir direto para uma letra | Deslizar o dedo na faixa de letras, à direita da lista |
| Achar um aplicativo | Tocar no campo embaixo da lista e digitar, com ou sem acento |
| Abrir o melhor resultado, que fica junto do campo | Confirmar no teclado |
| Pôr ou tirar do início, trocar o ícone, atualizar ou excluir | Segurar o aplicativo e escolher a opção |
| Mudar a ordem do início | Segurar um item e continuar arrastando |
| Criar uma pasta | Tocar no botão ao lado do título da lista, ou segurar um aplicativo e escolher "Pôr em pasta" |
| Pôr em uma pasta que já existe | Segurar o aplicativo e escolher "Pôr em pasta" |
| Mudar o ícone, o nome ou os aplicativos de uma pasta, pôr no início ou desfazer | Segurar a pasta |
| Desistir depois de mudar um aplicativo de lugar ou desfazer uma pasta | Tocar em "Voltar atrás", que aparece por seis segundos |
| Ver o calendário, com os feriados e as datas importantes | Tocar no horário ou na data. Tocar de novo fecha |
| Trocar de mês no calendário | Arrastar para o lado ou tocar nas setas |
| Pôr um widget no início | Segurar o espaço vazio e tocar em "Adicionar widget" |
| Mudar a cor, o tamanho ou remover um widget | Segurar o widget |
| Escolher a cidade da previsão | Tocar na previsão, à direita do relógio |
| Ver os próximos cinco dias | Tocar na previsão. Tocar de novo fecha |
| Trocar a cidade | Abrir os próximos dias e tocar no nome da cidade |
| Remover o relógio ou a previsão | Segurar um deles e tocar em "Remover" |
| Trazer de volta | Segurar o espaço vazio, tocar em "Adicionar widget" e escolher no grupo "Início" |
| Destravar os aplicativos recentes | Segurar o relógio e tocar em "Corrigir recentes" |

## Como instalar

1. Baixe o arquivo mais novo da pasta [`instaladores`](instaladores) no celular e abra.
2. Autorize a instalação. O Android avisa que o aplicativo é desconhecido porque ele não veio da loja.
3. Abra o **Início** e toque em "Usar como tela inicial".
4. Se quiser, toque em "Usar fundo preto", para o preto aparecer também atrás dos aplicativos recentes.

Depois de atualizar da 1.3 ou anterior, reinicie o celular uma vez, para o Android esquecer a configuração antiga dos [aplicativos recentes](docs/DOCUMENTACAO.md#aplicativos-recentes).

Para voltar ao launcher anterior, abra as configurações do Android, procure por aplicativos padrão e escolha o antigo.

## Como o código funciona

O aplicativo tem uma única `Activity`. As cinco telas (início, lista de aplicativos, troca de ícone, escolha da cidade e criação de pasta) já ficam montadas dentro dela, e o código só muda qual aparece. Entre o início e a lista, a tela acompanha o dedo. Os outros movimentos usam molas, que podem mudar de rumo no meio.

```mermaid
flowchart LR
    A[Android<br>aplicativos instalados] --> B[Catalogo]
    B --> C[Conversor]
    C --> D[Traco]
    D --> K[Enquadramento]
    C --> E[(Ícones prontos<br>em arquivo)]
    B --> F[MainActivity<br>cinco telas]
    G[(Preferencias)] <--> F
    P[Pastas<br>regras das pastas] <--> F
    H[Open-Meteo] --> I[Clima]
    I --> J[Tempo]
    J --> F
    I <--> G
```

1. **`Catalogo`** pede ao Android a lista de aplicativos, fora da linha principal, para não travar a tela.
2. **`Conversor`** transforma cada ícone em uma versão de uma cor só, no tamanho exato de cada tela, e guarda o resultado em arquivo. Cada ícone é convertido uma vez por versão do aplicativo.
3. **`Traco`** separa o símbolo do fundo quando o aplicativo não traz um desenho de uma cor, e **`Enquadramento`** garante que ele apareça inteiro e nítido.
4. **`MainActivity`** recebe a lista pronta e desenha as telas.
5. **`Pastas`** tem as regras do início e das pastas: quantos itens cabem e onde cada aplicativo fica. **`Preferencias`** guarda o resultado e os ícones trocados.
6. **`Gaveta`** faz as contas do arrasto entre o início e a lista, e **`Transicao`** as aplica na tela.
7. **`Recentes`** orienta quando os aplicativos recentes travam.
8. **`FundoPreto`** troca o papel de parede, só quando você pede.
9. **`Opcoes`** mostra as opções e a pergunta "em qual pasta?", **`Formulario`** é a tela de criar e editar uma pasta, e **`Recado`** traz o "Voltar atrás".
10. **`Mola`** faz as contas de cada movimento, e **`Movimento`** as leva para o ritmo da tela. **`Aperto`** responde ao toque, **`Fileira`** desliza os itens do início, **`PastaNaLista`** abre as pastas na lista, **`Ordem`** muda a ordem deles, **`Letras`** cuida da faixa de letras e **`Teclado`** faz o campo de busca subir junto com o teclado.
11. **`Clima`** busca a previsão e as cidades, e **`Tempo`** decide o que mostrar e com que desenho. **`Json`** lê as respostas.
12. **`Calendario`** abre ao tocar no horário, e **`Datas`** calcula os feriados de cada ano.

A lista só é refeita quando um aplicativo é instalado, atualizado ou removido. O relógio só é atualizado enquanto a tela inicial está visível, e a previsão é buscada no máximo uma vez por hora, também só com ela visível.

## Onde está cada coisa

```
app/src/main/
├── AndroidManifest.xml            declara o aplicativo como tela inicial
├── assets/                        fonte Manrope e a licença dela
├── java/com/lopex57/inicio/
│   ├── MainActivity.kt            as seis telas e os toques
│   ├── Pastas.kt                  regras do início e das pastas
│   ├── Opcoes.kt                  o que aparece ao segurar um item
│   ├── Formulario.kt              tela de criar e editar uma pasta
│   ├── PastaNaLista.kt           pasta aberta na lista de aplicativos
│   ├── Protecao.kt               abre o socorro se o launcher falhar
│   ├── Socorro.kt                tela com o erro e os aplicativos
│   ├── Recado.kt                  mensagem com "Voltar atrás"
│   ├── Medidas.kt                 altura das linhas e lugar das opções
│   ├── Mola.kt                    contas dos movimentos
│   ├── Movimento.kt               leva as molas para o ritmo da tela
│   ├── Aperto.kt                  resposta ao toque
│   ├── Fileira.kt                 itens do início e o movimento das pastas
│   ├── Ordem.kt                   segurar e arrastar para mudar a ordem
│   ├── Letras.kt                  faixa de letras da lista
│   ├── Indice.kt                  contas da faixa de letras
│   ├── Teclado.kt                 campo de busca acompanha o teclado
│   ├── Camada.kt                  fundo das opções
│   ├── Catalogo.kt                lista de aplicativos instalados
│   ├── Conversor.kt               padronização dos ícones
│   ├── Traco.kt                   separa o símbolo do fundo
│   ├── Enquadramento.kt           mede, enquadra e reduz o símbolo
│   ├── Gaveta.kt                  contas do arrasto
│   ├── Transicao.kt               leva o arrasto para a tela
│   ├── Recentes.kt                ajuda com os aplicativos recentes
│   ├── FundoPreto.kt              papel de parede preto
│   ├── Clima.kt                   busca da previsão e das cidades
│   ├── Tempo.kt                   regras da previsão
│   ├── Calendario.kt             calendário que abre ao tocar no horário
│   ├── Datas.kt                  feriados e outras datas
│   ├── Widgets.kt                widgets no início
│   ├── Vitrine.kt                contas e regras dos widgets
│   ├── Prateleira.kt             lugar dos widgets na tela
│   ├── EscolhaDeWidget.kt        lista de widgets para escolher
│   ├── Espelho.kt                cópia do widget segurado
│   ├── Json.kt                    leitura das respostas
│   ├── Desenho.kt                 desenhos dos aplicativos e das pastas
│   ├── Preferencias.kt            o que fica salvo
│   ├── Texto.kt                   comparação de nomes e regras da busca
│   └── Modelo.kt                  dados de um aplicativo
└── res/                           telas, cores, textos e desenhos
app/src/test/                      testes do arrasto, dos movimentos, da previsão, das datas, dos widgets, dos logotipos, das pastas e das telas
docs/                              documentação
instaladores/                      um instalador por versão, menos a 1.7 e a 1.8, que fechavam ao abrir
```

## Como gerar o instalador

Abra a pasta no Android Studio e aperte o botão de executar, ou rode:

```
./gradlew assembleDebug
```

O arquivo sai em `app/build/outputs/apk/debug`. Para rodar os testes, use `./gradlew test`. Leia antes a parte sobre a [chave de assinatura](docs/DOCUMENTACAO.md#chave-de-assinatura), que decide se o novo instalador atualiza por cima do antigo.

> Os instaladores deste repositório foram gerados com ferramentas de linha de comando. A geração pelo Android Studio está configurada, mas ainda não foi testada.

## Versões

| Versão | O que mudou |
|---|---|
| 1.10 | Relógio e previsão podem ser removidos e trazidos de volta, cada um separado |
| 1.9 | Widgets de outros aplicativos no início, sem cor ou com as cores originais |
| 1.8.2 | Correção da falha ao abrir e tela de socorro, que mostra o erro e os aplicativos se algo falhar |
| 1.8 | Calendário ao tocar no horário, com feriados nacionais, os de Londrina e datas importantes. Fechava ao abrir: use a 1.8.2 |
| 1.7 | Pastas na lista de aplicativos e ícone próprio para cada uma, sempre dentro do contorno de pasta. Fechava ao abrir: use a 1.8.2 |
| 1.6 | Resposta imediata ao toque, movimentos que podem mudar no meio, busca embaixo, faixa de letras, opções em coluna e ordem do início ao arrastar |
| 1.5 | Pastas na tela inicial, com criar, editar, desfazer e "Voltar atrás" |
| 1.4.1 | Logotipos sempre inteiros e nítidos, sem corte nas listas e sem borrão na troca de ícone |
| 1.4 | Previsão do tempo ao lado do relógio, próximos cinco dias e escolha da cidade |
| 1.3.1 | A tela acompanha o dedo ao abrir e fechar a lista, e correção nos aplicativos recentes |
| 1.3 | Barrinha de opções ao segurar, arrastar para abrir os aplicativos, início sem busca e fundo preto |
| 1.2 | Ícones sem círculo em volta, maiores e alinhados com o texto |
| 1.1 | Fundo preto absoluto e ícones brancos, com separação automática do símbolo |
| 1.0 | Primeira versão: início, busca e troca de ícone |

## Licenças

A fonte [Manrope](https://github.com/google/fonts/tree/main/ofl/manrope) usa a licença OFL, copiada em `app/src/main/assets/manrope-licenca.txt`. O código deste repositório ainda não tem uma licença definida.
