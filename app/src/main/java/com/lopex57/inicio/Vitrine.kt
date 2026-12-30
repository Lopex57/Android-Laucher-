package com.lopex57.inicio

/** Os widgets do próprio launcher, que já vêm no alto do início. */
enum class Proprio { RELOGIO, PREVISAO }

/** Um widget de outro aplicativo no início. O [id] é o número que o Android deu a ele; a [altura] é em dp. */
class Widget(val id: Int, val altura: Int, val colorido: Boolean = false)

/** Os widgets do início, de cima para baixo. Cada mudança devolve uma vitrine nova. */
class Vitrine(val widgets: List<Widget> = emptyList()) {
    fun com(id: Int, altura: Int): Vitrine = Vitrine(sem(id).widgets + Widget(id, altura))

    fun sem(id: Int): Vitrine = Vitrine(widgets.filter { it.id != id })

    fun comAltura(id: Int, altura: Int): Vitrine = trocar(id) { Widget(id, altura, it.colorido) }

    fun comCor(id: Int, colorido: Boolean): Vitrine = trocar(id) { Widget(id, it.altura, colorido) }

    /** Só os que o Android ainda conhece: os de um aplicativo desinstalado somem de lá. */
    fun so(ids: Set<Int>): Vitrine = Vitrine(widgets.filter { it.id in ids })

    fun guardar(): String = widgets.joinToString("\n") { "${it.id};${it.altura};${if (it.colorido) 1 else 0}" }

    private fun trocar(id: Int, por: (Widget) -> Widget): Vitrine =
        Vitrine(widgets.map { if (it.id == id) por(it) else it })

    companion object {
        /** Uma linha estragada é pulada, para o resto continuar valendo. */
        fun ler(texto: String?): Vitrine {
            val lidos = texto.orEmpty().split('\n').mapNotNull { linha ->
                val partes = linha.split(';')
                val id = partes[0].toIntOrNull()
                val altura = partes.getOrNull(1)?.toIntOrNull()
                if (partes.size != 3 || id == null || altura == null || altura <= 0) null
                else Widget(id, altura, partes[2] == "1")
            }
            return Vitrine(lidos.distinctBy { it.id })
        }
    }
}

/** Quantos quadrados da tela inicial comum esta medida ocupa, pela conta do Android. */
fun quadrados(emDp: Int): Int = ((emDp + 30 + 69) / 70).coerceAtLeast(1)

/** A altura com que um widget entra, em dp. */
fun alturaDeEntrada(quadrados: Int, minimo: Int): Int = maxOf(minimo, quadrados * 70 - 14)

/** Encolhe para caber no que está [livre]. Nulo se não couber nem no menor tamanho dele. */
fun alturaDoNovo(desejada: Int, minimo: Int, livre: Int): Int? =
    if (livre < minimo) null else minOf(desejada, livre)

/** O que sobra para mais um widget, já sem o vão entre ele e os outros. */
fun livreParaMais(espaco: Int, alturas: List<Int>, vao: Int): Int = espaco - alturas.sum() - vao * alturas.size

/**
 * As alturas para o espaço que há agora, que muda com os itens e os avisos do início. Com
 * pouco lugar todos encolhem um pouco, até o mínimo de cada um. Se nem assim couberem, os
 * de baixo ficam com zero e voltam quando houver lugar.
 */
fun alturasQueCabem(desejadas: List<Int>, minimos: List<Int>, espaco: Int, vao: Int): List<Int> {
    val menores = desejadas.indices.map { minOf(desejadas[it], minimos[it]) }
    var cabem = desejadas.size
    while (cabem > 0 && menores.take(cabem).sum() + vao * (cabem - 1) > espaco) cabem--
    val folga = espaco - vao * (cabem - 1) - menores.take(cabem).sum()
    val pedido = desejadas.take(cabem).sum() - menores.take(cabem).sum()
    return desejadas.indices.map { i ->
        when {
            i >= cabem -> 0
            folga >= pedido -> desejadas[i]
            else -> menores[i] + ((desejadas[i] - menores[i]).toLong() * folga / pedido).toInt()
        }
    }
}
