# Início

Launcher minimalista para Android, feito para reduzir distração. Substitui a tela inicial do celular por um relógio, a previsão do tempo e até cinco aplicativos favoritos, tudo em branco sobre preto. A única cor fica no desenho do tempo. O resto fica a um arrasto de distância.

- Android 8.0 ou mais novo
- Kotlin, sem nenhuma biblioteca externa
- Internet só para a previsão, no [Open-Meteo](https://open-meteo.com), com a cidade que você digita. Sem acesso à localização, contatos ou arquivos
- Instalador com cerca de 255 KB

Para os detalhes de cada parte, veja a [documentação completa](docs/DOCUMENTACAO.md).

## Como usar

| O que fazer | Como |
|---|---|
| Abrir um favorito | Tocar nele |
| Ver todos os aplicativos | Arrastar para cima no início |
| Voltar ao início | Puxar a lista para baixo |
| Achar um aplicativo | Tocar no campo da lista e digitar, com ou sem acento |
| Abrir o primeiro resultado | Confirmar no teclado |
| Pôr ou tirar do início, trocar o ícone, atualizar ou excluir | Segurar o aplicativo e escolher na barrinha |
| Escolher a cidade da previsão | Tocar na previsão, à direita do relógio |
| Ver os próximos cinco dias | Tocar na previsão. Tocar de novo fecha |
| Trocar a cidade | Abrir os próximos dias e tocar no nome da cidade |
| Destravar os aplicativos recentes | Segurar o relógio e seguir a orientação |

## Como instalar

1. Baixe o arquivo mais novo da pasta [`instaladores`](instaladores) no celular e abra.
2. Autorize a instalação. O Android avisa que o aplicativo é desconhecido porque ele não veio da loja.
3. Abra o **Início** e toque em "Usar como tela inicial".
4. Se quiser, toque em "Usar fundo preto", para o preto aparecer também atrás dos aplicativos recentes.

Depois de atualizar da 1.3 ou anterior, reinicie o celular uma vez, para o Android esquecer a configuração antiga dos [aplicativos recentes](docs/DOCUMENTACAO.md#aplicativos-recentes).

Para voltar ao launcher anterior, abra as configurações do Android, procure por aplicativos padrão e escolha o antigo.

## Como o código funciona

O aplicativo tem uma única `Activity`. As quatro telas (início, lista de aplicativos, troca de ícone e escolha da cidade) já ficam montadas dentro dela, e o código só muda qual aparece. Entre o início e a lista, a tela acompanha o dedo.

```mermaid
flowchart LR
    A[Android<br>aplicativos instalados] --> B[Catalogo]
    B --> C[Conversor]
    C --> D[Traco]
    D --> K[Enquadramento]
    C --> E[(Ícones prontos<br>em arquivo)]
    B --> F[MainActivity<br>quatro telas]
    G[(Preferencias)] <--> F
    H[Open-Meteo] --> I[Clima]
    I --> J[Tempo]
    J --> F
    I <--> G
```

1. **`Catalogo`** pede ao Android a lista de aplicativos, fora da linha principal, para não travar a tela.
2. **`Conversor`** transforma cada ícone em uma versão de uma cor só, no tamanho exato de cada tela, e guarda o resultado em arquivo. Cada ícone é convertido uma vez por versão do aplicativo.
3. **`Traco`** separa o símbolo do fundo quando o aplicativo não traz um desenho de uma cor, e **`Enquadramento`** garante que ele apareça inteiro e nítido.
4. **`MainActivity`** recebe a lista pronta e desenha as telas.
5. **`Preferencias`** guarda os favoritos e os ícones trocados.
6. **`Gaveta`** faz as contas do arrasto entre o início e a lista, e **`Transicao`** as aplica na tela.
7. **`Recentes`** orienta quando os aplicativos recentes travam.
8. **`FundoPreto`** troca o papel de parede, só quando você pede.
9. **`Clima`** busca a previsão e as cidades, e **`Tempo`** decide o que mostrar e com que desenho. **`Json`** lê as respostas.

A lista só é refeita quando um aplicativo é instalado, atualizado ou removido. O relógio só é atualizado enquanto a tela inicial está visível, e a previsão é buscada no máximo uma vez por hora, também só com ela visível.

## Onde está cada coisa

```
app/src/main/
├── AndroidManifest.xml            declara o aplicativo como tela inicial
├── assets/                        fonte Manrope e a licença dela
├── java/com/lopex57/inicio/
│   ├── MainActivity.kt            as quatro telas e os toques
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
│   ├── Json.kt                    leitura das respostas
│   ├── Desenho.kt                 desenhos da troca de ícone
│   ├── Preferencias.kt            o que fica salvo
│   └── Modelo.kt                  dados de um aplicativo e regras da busca
└── res/                           telas, cores, textos e desenhos
app/src/test/                      testes do arrasto, da previsão, dos logotipos e das telas
docs/                              documentação
instaladores/                      um instalador por versão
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
| 1.4.1 | Logotipos sempre inteiros e nítidos, sem corte nas listas e sem borrão na troca de ícone |
| 1.4 | Previsão do tempo ao lado do relógio, próximos cinco dias e escolha da cidade |
| 1.3.1 | A tela acompanha o dedo ao abrir e fechar a lista, e correção nos aplicativos recentes |
| 1.3 | Barrinha de opções ao segurar, arrastar para abrir os aplicativos, início sem busca e fundo preto |
| 1.2 | Ícones sem círculo em volta, maiores e alinhados com o texto |
| 1.1 | Fundo preto absoluto e ícones brancos, com separação automática do símbolo |
| 1.0 | Primeira versão: início, busca e troca de ícone |

## Licenças

A fonte [Manrope](https://github.com/google/fonts/tree/main/ofl/manrope) usa a licença OFL, copiada em `app/src/main/assets/manrope-licenca.txt`. O código deste repositório ainda não tem uma licença definida.
