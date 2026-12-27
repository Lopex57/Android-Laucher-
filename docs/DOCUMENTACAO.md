# Documentação do Início

Referente à versão 1.2.

## Sumário

1. [Objetivo e decisões](#objetivo-e-decisões)
2. [As três telas](#as-três-telas)
3. [Como o Android reconhece o launcher](#como-o-android-reconhece-o-launcher)
4. [Do celular à tela: o caminho dos dados](#do-celular-à-tela-o-caminho-dos-dados)
5. [Arquivo por arquivo](#arquivo-por-arquivo)
6. [Padronização dos ícones](#padronização-dos-ícones)
7. [Busca](#busca)
8. [O que fica salvo](#o-que-fica-salvo)
9. [Visual](#visual)
10. [Desempenho](#desempenho)
11. [Privacidade](#privacidade)
12. [Geração do instalador](#geração-do-instalador)
13. [Como fazer mudanças comuns](#como-fazer-mudanças-comuns)
14. [Limitações conhecidas](#limitações-conhecidas)
15. [O que foi testado](#o-que-foi-testado)
16. [Histórico de versões](#histórico-de-versões)

## Objetivo e decisões

O objetivo é reduzir distração: poucos aplicativos à vista, sem cores disputando atenção, e um passo a mais para abrir o que não é essencial. A segunda exigência é não deixar o celular mais lento.

| Decisão | Motivo |
|---|---|
| Kotlin com os componentes do próprio Android | Um launcher conversa o tempo todo com o sistema. Sem bibliotecas, o instalador fica pequeno e abre rápido |
| Uma só `Activity` para as três telas | A troca é imediata, sem criar nem destruir telas |
| Sem animações | Menos trabalho para o celular e menos estímulo visual |
| Fundo preto puro | Em telas OLED, pontos pretos ficam apagados |
| No máximo cinco favoritos | O limite faz parte da proposta: o resto passa pela busca |
| Sem acesso à internet | Não há nada para sincronizar |

## As três telas

### Início

Mostra hora, data, até cinco favoritos e o campo que leva à busca. Enquanto o aplicativo não for a tela inicial padrão, aparece também "Usar como tela inicial".

Na primeira abertura, os favoritos são escolhidos automaticamente: telefone, mensagens, agenda, câmera e música. Os que não forem encontrados ficam de fora.

### Busca

Lista todos os aplicativos em ordem alfabética e abre o teclado. A lista é filtrada a cada letra. Confirmar no teclado abre o primeiro resultado.

### Trocar ícone

Abre ao segurar um aplicativo, no início ou na busca. Permite:

- escolher um entre 24 desenhos;
- voltar ao ícone automático;
- pôr ou tirar o aplicativo do início.

A escolha do desenho só vale depois de tocar em "Usar este ícone". Pôr ou tirar do início vale na hora.

### Navegação

| Situação | Resultado |
|---|---|
| Voltar na troca de ícone | Volta para a tela de onde ela foi aberta |
| Voltar na busca | Vai para o início |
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
| `excludeFromRecents="true"` | Não aparece entre os aplicativos recentes |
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
    loop cada aplicativo
        C->>V: obter(ícone)
        V-->>C: imagem pronta, do arquivo ou convertida agora
    end
    C-->>M: receberApps(lista), na linha principal
    M->>M: desenha favoritos e lista
```

Quando algo é instalado, atualizado ou removido, o Android avisa o `Catalogo`. Ele espera 400 milésimos de segundo, para juntar avisos seguidos, e refaz a lista uma vez.

## Arquivo por arquivo

Todos ficam em `app/src/main/java/com/lopex57/inicio`.

### `MainActivity.kt`

A tela inicial e tudo o que responde a toques.

| Parte | Função |
|---|---|
| `onCreate` | Carrega a fonte, monta as telas e inicia o catálogo |
| `onStart` / `onStop` | Liga e desliga o aviso de minuto do relógio; ao sair, volta ao início |
| `onNewIntent` | Trata o botão de início com o launcher já aberto |
| `mostrar` | Troca de tela e controla o teclado |
| `receberApps` | Recebe a lista e define os favoritos na primeira vez |
| `filtrar` | Aplica a busca |
| `trocarIcone`, `escolherDesenho`, `alternarFavorito` | Tela de troca |
| `desenharIcone` | Decide qual imagem mostrar para um aplicativo |
| `ajustarBordas` | Reserva espaço para as barras do sistema e o teclado |
| `ehPadrao`, `pedirParaSerPadrao` | Situação de tela inicial padrão |

`ListaDeApps` e `GradeDeDesenhos` são os adaptadores da lista e da grade. Os dois reaproveitam as linhas que saem da tela.

### `Catalogo.kt`

Obtém os aplicativos com `LauncherApps`, a interface do Android feita para launchers. Inclui o perfil de trabalho, se existir, e deixa de fora o próprio launcher.

Também descobre qual aplicativo faz cada função neste celular, por exemplo, qual é o de câmera. Para cada tipo, tenta o padrão do sistema e, se não houver, procura entre os que vieram de fábrica. São 13 tipos: telefone, mensagem, agenda, câmera, música, e-mail, mapa, fotos, contatos, navegador, calculadora, relógio e configurações.

### `Conversor.kt`

Converte os ícones e guarda o resultado. Explicado em [Padronização dos ícones](#padronização-dos-ícones).

### `Traco.kt`

Contém `tracoBranco`, a função que separa o símbolo do fundo. Trabalha só com listas de números, sem depender do Android, e por isso pode ser testada em qualquer computador.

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

### Como a conversão decide

```mermaid
flowchart TD
    A[Ícone original] --> B{Android 13+ e traz<br>versão de uma cor?}
    B -- sim --> C[Pinta de branco]
    B -- não --> D{Tem camadas separadas<br>de fundo e símbolo?}
    D -- sim --> E{Há um símbolo claro?}
    E -- sim --> F[Símbolo branco,<br>fundo transparente]
    E -- não --> G[Tons de cinza,<br>cantos arredondados]
    D -- não --> G
```

### Como o símbolo é separado

`tracoBranco` recebe duas imagens do mesmo tamanho: o fundo sozinho e o ícone completo.

1. Compara os dois, ponto a ponto. A diferença é a maior entre vermelho, verde e azul, de 0 a 255.
2. Diferenças abaixo de 20 são ignoradas.
3. Se os pontos diferentes cobrirem menos de 2% ou mais de 60% da imagem, não há símbolo claro e a função devolve nulo.
4. Os 30% mais diferentes ficam totalmente brancos. Os demais ficam proporcionalmente transparentes, e assim os detalhes são preservados.

Comparar com o fundo, e não com uma cor fixa, faz o método funcionar também com fundos em degradê.

### Arquivos guardados

As imagens ficam em `icones`, dentro da pasta temporária do aplicativo. O nome tem esta forma:

```
v3_<tamanho>_<chave>_<data da última atualização>.png
```

- Quando o aplicativo é atualizado, a data muda e o ícone é refeito.
- Quando as regras de conversão mudam, é preciso aumentar o número depois do `v` em `nomeDoArquivo`. Sem isso, o celular continua mostrando as imagens antigas.
- A cada recarga, os arquivos sem uso são apagados.

## Busca

O texto digitado e os nomes passam por `simplificar`, então "camera", "Câmera" e "CÂMERA" são iguais. Os resultados saem nesta ordem:

1. nomes que começam com o texto;
2. nomes em que outra palavra começa com o texto, como "maps" em "Google Maps";
3. nomes que contêm o texto.

Dentro de cada grupo, vale a ordem alfabética.

## O que fica salvo

Em `SharedPreferences`, no arquivo `inicio`:

| Nome | Conteúdo |
|---|---|
| `favoritos` | Chaves dos favoritos, uma por linha, na ordem em que aparecem |
| `desenho:<chave>` | Código do desenho escolhido; ausente quando é o automático |

Um favorito desinstalado some do início, mas continua anotado. Ele é descartado na próxima vez que os favoritos forem alterados.

## Visual

As cores ficam em `res/values/cores.xml`:

| Nome | Valor | Uso |
|---|---|---|
| `fundo` | `#000000` | Todas as telas |
| `texto` | `#FFFFFF` | Relógio, nomes e desenhos |
| `texto_suave` | `#ADADAD` | Data, avisos e campo de busca |
| `borda` | branco a 30% | Contorno da busca no início |
| `borda_ativa` | branco a 45% | Contorno do campo na tela de busca |

- **Fonte:** Manrope, em um único arquivo com peso variável. O relógio usa peso 300, os textos 400 e os títulos 500.
- **Desenhos:** vetores em uma área de 24 por 24, com linha de 1,6 e pontas arredondadas.
- **Margem lateral:** 32 dp em todas as telas.

## Desempenho

- Nenhum serviço em segundo plano nem consulta repetida.
- O relógio recebe o aviso de minuto do próprio Android, e só com a tela inicial visível.
- A lista e os ícones ficam na memória depois da primeira carga.
- Conversão, leitura de arquivos e consulta de aplicativos acontecem fora da linha principal.
- A primeira abertura depois de instalar é a mais lenta, porque todos os ícones são convertidos.

Parte da experiência não depende deste código. A tela de aplicativos recentes e as animações de abrir e fechar costumam pertencer ao launcher de fábrica, e o comportamento varia conforme a marca.

## Privacidade

- O aplicativo não pede nenhuma permissão. Sem a de internet, não consegue enviar dados.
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

### Nova versão

1. Aumente `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Se a conversão de ícones mudou, aumente o número em `nomeDoArquivo`.
3. Gere o instalador e copie para `instaladores`.
4. Atualize o histórico no README e nesta documentação.

## Como fazer mudanças comuns

**Mudar uma cor.** Edite `res/values/cores.xml`. A cor `texto` também é aplicada aos ícones convertidos; se ela mudar, aumente o número em `nomeDoArquivo`.

**Adicionar um desenho.** Crie `res/drawable/desenho_nome.xml` copiando um existente e acrescente uma linha em `Desenho.kt`. Não mude o código dos desenhos que já existem, porque é ele que fica salvo.

**Mudar o limite de favoritos.** Altere `MAXIMO_DE_FAVORITOS` em `Preferencias.kt` e o texto `cheio` em `res/values/textos.xml`. A tela inicial não rola, então confira se cabe.

**Mudar os favoritos iniciais.** Altere `FAVORITOS_INICIAIS` no fim de `MainActivity.kt`. Só vale para quem ainda não abriu o aplicativo.

**Reconhecer mais um tipo de aplicativo.** Acrescente o desenho e o chamado correspondente em `TIPOS`, no fim de `Catalogo.kt`.

## Limitações conhecidas

- Funciona só com o celular em pé.
- Não aceita pastas, miniaplicativos nem papel de parede.
- Não mostra avisos de mensagens não lidas.
- Não permite reordenar os favoritos: um novo entra sempre no fim.
- Não há atalho para desinstalar um aplicativo.
- Aplicativos do perfil de trabalho aparecem sem marca que os diferencie.
- Em telas muito baixas, os cinco favoritos podem não caber.
- Os textos existem só em português.

## O que foi testado

| Item | Situação |
|---|---|
| Compilação e assinatura das três versões | Feito |
| Regra da busca | Testada em computador, com cinco nomes |
| Separação do símbolo | Testada em computador, com quatro ícones de teste |
| Tela inicial da 1.1 | Aberta em um celular real |
| Tela inicial da 1.2 | Ainda não confirmada em celular |
| Busca e troca de ícone | Ainda não confirmadas em celular |
| Geração pelo Android Studio | Ainda não testada |

Não há testes automáticos no projeto.

## Histórico de versões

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
