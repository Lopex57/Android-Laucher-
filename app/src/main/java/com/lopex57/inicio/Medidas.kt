package com.lopex57.inicio

/** Onde a barrinha ou o painel começa: acima da linha ou, sem espaço, abaixo, sempre dentro da tela. */
fun lugarDoPainel(topoDaLinha: Int, alturaDaLinha: Int, painel: Int, tela: Int): Int {
    val acima = topoDaLinha - painel
    if (acima >= 0) return acima
    return minOf(topoDaLinha + alturaDaLinha, tela - painel).coerceAtLeast(0)
}

/**
 * A altura de cada linha do início, em dp. Só diminui em telas baixas, para uma pasta
 * cheia ou os próximos dias caberem; a tela inicial não rola, porque arrastar abre os
 * aplicativos.
 */
fun alturaDaLinha(telaEmDp: Int, linhas: Int): Int =
    if (linhas == 0) LINHA_NORMAL
    else ((telaEmDp - FORA_DA_LISTA) / linhas).coerceIn(MENOR_LINHA, LINHA_NORMAL)

/** A mesma altura do item_favorito.xml. */
const val LINHA_NORMAL = 64
private const val MENOR_LINHA = 40

/** O que os próximos dias ocupam com um dia só: as margens, a linha e o nome da cidade. */
const val UM_DIA = 120

/** O relógio, a data, as margens e as barras do Android, em dp. */
private const val FORA_DA_LISTA = 280
