package com.lopex57.inicio

import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import kotlin.math.hypot

/**
 * A resposta ao toque: o que está embaixo do dedo encolhe e escurece um pouco assim que ele
 * encosta, e volta quando ele sai ou começa a arrastar.
 *
 * Só vê os toques, sem tomar nenhum. Nas opções, em vez de encolher, a linha clareia.
 */
class Aperto(private val raiz: ViewGroup, private val folga: Int, private val listaRolando: () -> Boolean) {
    private class Marca(val vista: View, val capa: Drawable, val encolhe: Boolean) {
        val mola = Mola()
    }

    private val movimento = Movimento(::pintar)
    private val marcas = ArrayList<Marca>()
    private var atual: Marca? = null
    private var x = 0f
    private var y = 0f

    fun tratar(toque: MotionEvent) {
        when (toque.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                x = toque.x
                y = toque.y
                // Encostar em uma lista que ainda rola serve só para pará-la.
                if (!listaRolando()) alvo(raiz, x, y)?.takeIf { it.id !in SEM_RESPOSTA }?.let { apertar(it) }
            }
            MotionEvent.ACTION_MOVE -> if (hypot(toque.x - x, toque.y - y) > folga) soltar()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> soltar()
        }
    }

    fun soltar() {
        atual?.let { movimento.ir(it.mola, 0f, 0.3f) }
        atual = null
    }

    /** Desfaz tudo de uma vez, para outro movimento assumir o item. */
    fun esquecer() {
        atual = null
        for (marca in marcas) limpar(marca.vista)
        marcas.clear()
    }

    private fun apertar(vista: View) {
        soltar()
        val marca = marcas.firstOrNull { it.vista === vista } ?: nova(vista)
        atual = marca
        movimento.ir(marca.mola, 1f, 0.12f)
    }

    private fun nova(vista: View): Marca {
        val opcao = generateSequence(vista.parent) { it.parent }.any { it is Camada }
        val capa = vista.context.getDrawable(if (opcao) R.drawable.toque_opcao else R.drawable.toque)!!.mutate()
        capa.alpha = 0
        vista.foreground = capa
        vista.pivotX = minOf(vista.width / 2f, 90 * vista.resources.displayMetrics.density)
        vista.pivotY = vista.height / 2f
        return Marca(vista, capa, !opcao).also { marcas += it }
    }

    private fun pintar() {
        val prontas = marcas.filter { it !== atual && it.mola.parada }
        for (marca in prontas) limpar(marca.vista)
        marcas.removeAll(prontas)
        for (marca in marcas) {
            val quanto = marca.mola.x.coerceIn(0f, 1f)
            marca.capa.alpha = (255 * quanto).toInt()
            if (marca.encolhe) escala(marca.vista, 1f - 0.035f * quanto)
        }
    }

    private fun limpar(vista: View) {
        vista.foreground = null
        escala(vista, 1f)
    }

    private fun escala(vista: View, quanto: Float) {
        vista.scaleX = quanto
        vista.scaleY = quanto
    }

    /** A vista que vai receber este toque, seguindo a mesma ordem que o Android. */
    private fun alvo(vista: View, x: Float, y: Float): View? {
        if (vista is Camada && !vista.recebeToques) return null
        // Um widget responde ao toque do jeito do aplicativo dele.
        if (vista is Prateleira) return null
        if (vista is ViewGroup) for (i in vista.childCount - 1 downTo 0) {
            val filha = vista.getChildAt(i)
            val dx = x - filha.left - filha.translationX
            val dy = y + vista.scrollY - filha.top - filha.translationY
            if (filha.visibility != View.VISIBLE || dx < 0 || dy < 0 || dx >= filha.width || dy >= filha.height) continue
            alvo(filha, dx, dy)?.let { return it }
        }
        val recebe = vista.isClickable || vista.parent is AbsListView
        return if (recebe && vista.isEnabled) vista else null
    }

    private companion object {
        /** Os que recebem toques, mas não são botões: fundos, painéis, listas e campos de texto. */
        val SEM_RESPOSTA = setOf(
            R.id.opcoes, R.id.barra, R.id.painel, R.id.espaco, R.id.espaco_da_lista, R.id.letras, R.id.titulo_da_lista,
            R.id.recado_inicio, R.id.recado_busca, R.id.recado_aberta, R.id.recado_pasta,
            R.id.lista, R.id.achados, R.id.pasta_lista, R.id.cidade_lista, R.id.widgets_lista, R.id.desenhos, R.id.desenhos_da_pasta,
            R.id.campo, R.id.cidade_campo, R.id.pasta_nome
        )
    }
}
