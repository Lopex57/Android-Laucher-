# Início

Launcher minimalista para Android, feito para reduzir distração. Substitui a tela inicial do celular por um relógio, cinco aplicativos favoritos e uma busca, tudo em branco sobre preto.

- Android 8.0 ou mais novo
- Kotlin, sem nenhuma biblioteca externa
- Nenhuma permissão, nem de internet
- Instalador com cerca de 175 KB

Para os detalhes de cada parte, veja a [documentação completa](docs/DOCUMENTACAO.md).

## Como usar

| O que fazer | Como |
|---|---|
| Abrir um favorito | Tocar nele |
| Achar qualquer aplicativo | Tocar em "Buscar aplicativo" e digitar, com ou sem acento |
| Abrir o primeiro resultado | Confirmar no teclado |
| Trocar o ícone | Segurar o aplicativo |
| Pôr ou tirar do início | Segurar o aplicativo e tocar em "Pôr no início" ou "Tirar do início" |

## Como instalar

1. Baixe o arquivo mais novo da pasta [`instaladores`](instaladores) no celular e abra.
2. Autorize a instalação. O Android avisa que o aplicativo é desconhecido porque ele não veio da loja.
3. Abra o **Início** e toque em "Usar como tela inicial".

Para voltar ao launcher anterior, abra as configurações do Android, procure por aplicativos padrão e escolha o antigo.

## Como o código funciona

O aplicativo tem uma única `Activity`. As três telas (início, busca e troca de ícone) já ficam montadas dentro dela, e o código só mostra uma e esconde as outras. Por isso a troca é imediata e sem animação.

```mermaid
flowchart LR
    A[Android<br>aplicativos instalados] --> B[Catalogo]
    B --> C[Conversor]
    C --> D[Traco]
    C --> E[(Ícones prontos<br>em arquivo)]
    B --> F[MainActivity<br>três telas]
    G[(Preferencias)] <--> F
```

1. **`Catalogo`** pede ao Android a lista de aplicativos, fora da linha principal, para não travar a tela.
2. **`Conversor`** transforma cada ícone em uma versão de uma cor só e guarda o resultado em arquivo. Cada ícone é convertido uma vez por versão do aplicativo.
3. **`Traco`** cuida do caso mais difícil: separar o símbolo do fundo quando o aplicativo não traz um desenho de uma cor.
4. **`MainActivity`** recebe a lista pronta e desenha as telas.
5. **`Preferencias`** guarda os favoritos e os ícones trocados.

A lista só é refeita quando um aplicativo é instalado, atualizado ou removido. O relógio só é atualizado enquanto a tela inicial está visível.

## Onde está cada coisa

```
app/src/main/
├── AndroidManifest.xml            declara o aplicativo como tela inicial
├── assets/                        fonte Manrope e a licença dela
├── java/com/lopex57/inicio/
│   ├── MainActivity.kt            as três telas e os toques
│   ├── Catalogo.kt                lista de aplicativos instalados
│   ├── Conversor.kt               padronização dos ícones
│   ├── Traco.kt                   separa o símbolo do fundo
│   ├── Desenho.kt                 desenhos da troca de ícone
│   ├── Preferencias.kt            o que fica salvo
│   └── Modelo.kt                  dados de um aplicativo e regras da busca
└── res/                           telas, cores, textos e desenhos
docs/                              documentação
instaladores/                      um instalador por versão
```

## Como gerar o instalador

Abra a pasta no Android Studio e aperte o botão de executar, ou rode:

```
./gradlew assembleDebug
```

O arquivo sai em `app/build/outputs/apk/debug`. Leia antes a parte sobre a [chave de assinatura](docs/DOCUMENTACAO.md#chave-de-assinatura), que decide se o novo instalador atualiza por cima do antigo.

> Os instaladores deste repositório foram gerados com ferramentas de linha de comando. A geração pelo Android Studio está configurada, mas ainda não foi testada.

## Versões

| Versão | O que mudou |
|---|---|
| 1.2 | Ícones sem círculo em volta, maiores e alinhados com o texto |
| 1.1 | Fundo preto absoluto e ícones brancos, com separação automática do símbolo |
| 1.0 | Primeira versão: início, busca e troca de ícone |

## Licenças

A fonte [Manrope](https://github.com/google/fonts/tree/main/ofl/manrope) usa a licença OFL, copiada em `app/src/main/assets/manrope-licenca.txt`. O código deste repositório ainda não tem uma licença definida.
