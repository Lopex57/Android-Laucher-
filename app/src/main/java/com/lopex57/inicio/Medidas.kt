package com.lopex57.inicio

import kotlin.math.abs
import kotlin.math.sign

/** Quanto deste trecho do caminho já passou, de 0 a 1. */
fun trecho(parte: Float, de: Float, ate: Float): Float = ((parte - de) / (ate - de)).coerceIn(0f, 1f)

/** Quanto a tela cede quando o dedo passa da beirada: cada vez menos. */
fun elastico(passou: Float, alcance: Float): Float =
    sign(passou) * (1 - 1 / (abs(passou) * 0.55f / alcance + 1)) * alcance

/** Onde as opções começam, e se ficam acima do item. */
data class Lugar(val y: Int, val acima: Boolean)

/** Acima do item, junto do dedo; sem espaço, abaixo; e sempre dentro da tela. */
fun lugarDoMenu(topo: Int, linha: Int, menu: Int, tela: Int, folga: Int): Lugar {
    val acima = topo - folga - menu
    if (acima >= 0) return Lugar(acima, true)
    return Lugar(minOf(topo + linha + folga, tela - menu).coerceAtLeast(0), false)
}

/** O lugar em que o item cai se for solto agora. O [y] é o alto dele, a partir do alto da lista. */
fun lugarAoArrastar(y: Float, altura: Int, quantos: Int): Int =
    Math.round(y / altura).coerceIn(0, quantos - 1)

/**
 * A altura de cada linha do início, em dp. Só diminui em telas baixas, para uma pasta
 * cheia ou os próximos dias caberem; a tela inicial não rola, porque arrastar abre os
 * aplicativos.
 */
fun alturaDaLinha(telaEmDp: Int, linhas: Int): Int =
    if (linhas == 0) LINHA_NORMAL
    else ((telaEmDp - FORA_DA_LISTA) / linhas).coerceIn(MENOR_LINHA, LINHA_NORMAL)

/** O mesmo para uma pasta aberta na lista, onde não há relógio. */
fun alturaNaLista(telaEmDp: Int, linhas: Int): Int =
    if (linhas == 0) LINHA_DA_LISTA
    else ((telaEmDp - FORA_DA_ABERTA) / linhas).coerceIn(MENOR_LINHA, LINHA_DA_LISTA)

/**
 * A altura de cada dia do calendário, em dp. Em telas baixas eles encolhem, para sobrar
 * lugar embaixo para as datas do mês. É a mesma em todos os meses, com cinco semanas ou seis.
 */
fun alturaDoDia(telaEmDp: Int): Int = ((telaEmDp - FORA_DOS_DIAS) / 6).coerceIn(32, 50)

/** O relógio, os títulos do calendário, três datas, as margens e as barras do Android, em dp. */
private const val FORA_DOS_DIAS = 538

/** A mesma altura do item_app.xml. */
const val LINHA_DA_LISTA = 60

/** O recado, a margem de baixo e as barras do Android, em dp. */
private const val FORA_DA_ABERTA = 200

/** A mesma altura do item_favorito.xml. */
const val LINHA_NORMAL = 64
private const val MENOR_LINHA = 40

/** O que os próximos dias ocupam com um dia só: as margens, a linha e o nome da cidade. */
const val UM_DIA = 120

/** O relógio, a data, as margens e as barras do Android, em dp. */
private const val FORA_DA_LISTA = 280
