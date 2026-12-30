package com.lopex57.inicio

/** O grupo das pastas, que vem antes das letras. Na faixa, é o desenho de uma pasta. */
const val PASTAS = "Pastas"

/** Uma letra da faixa ao lado da lista e a posição do primeiro aplicativo dela. */
class Letra(val nome: String, val primeiro: Int)

/** A letra de um nome já simplificado. Números, símbolos e emojis ficam todos em "#". */
fun letraDe(nomeDeBusca: String): String {
    val primeira = nomeDeBusca.firstOrNull() ?: return "#"
    return if (primeira.isLetter()) primeira.uppercaseChar().toString() else "#"
}

/** Os grupos que existem na lista, na ordem dela, a partir do grupo de cada linha. */
fun indice(grupos: List<String>): List<Letra> =
    grupos.mapIndexed { i, grupo -> Letra(grupo, i) }.distinctBy { it.nome }

/** A letra embaixo do dedo. Antes da primeira ou depois da última, vale a mais próxima. */
fun letraNoDedo(y: Float, lado: Float, quantas: Int): Int = (y / lado).toInt().coerceIn(0, quantas - 1)

/** A altura de cada letra: a normal ou, se não couberem todas, uma menor. */
fun ladoDaLetra(quantas: Int, altura: Int, normal: Int): Int = if (quantas == 0) normal else minOf(normal, altura / quantas)

/**
 * A transparência de um aplicativo enquanto o dedo percorre as letras.
 *
 * @param letras de 0, com a lista como sempre, a 1, com a letra grande à mostra
 * @param encoberta de 0 a 1, quanto a letra grande passa por cima da linha
 */
fun forcaDaLinha(letras: Float, escolhida: Boolean, encoberta: Float): Float {
    val apagada = if (escolhida) 1f else 1f - 0.76f * letras.coerceIn(0f, 1f)
    // Some logo no começo e volta só no fim, quando a letra grande já se foi.
    return apagada * (1f - trecho(letras, 0f, 0.22f) * encoberta)
}
