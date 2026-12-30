package com.lopex57.inicio

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup

/**
 * Empilha os widgets no vazio do início. As alturas são decididas aqui, na hora de medir,
 * porque o espaço muda com a quantidade de itens e de avisos embaixo dele.
 */
class Prateleira(context: Context, atributos: AttributeSet?) : ViewGroup(context, atributos) {
    private var desejadas: List<Int> = emptyList()
    private var minimos: List<Int> = emptyList()
    private val vao = (VAO * resources.displayMetrics.density + 0.5f).toInt()

    /** As alturas de agora, em pontos. Zero para quem não coube. */
    var alturas: List<Int> = emptyList()
        private set

    /** Enquanto some, tudo fica do tamanho que estava, mesmo que o espaço já tenha mudado. */
    var congelada = false
        set(valor) {
            if (field && !valor) requestLayout()
            field = valor
        }

    /** Avisa que um widget ganhou outro tamanho. */
    var aoMedir: (() -> Unit)? = null

    /** Na mesma ordem das vistas, em pontos. */
    fun arrumar(desejadas: List<Int>, minimos: List<Int>) {
        this.desejadas = desejadas
        this.minimos = minimos
        requestLayout()
    }

    override fun onMeasure(largura: Int, altura: Int) {
        val w = MeasureSpec.getSize(largura)
        val h = MeasureSpec.getSize(altura)
        setMeasuredDimension(w, h)
        if (!congelada || alturas.size != childCount) alturas = alturasQueCabem(desejadas, minimos, h, vao)
        for (i in 0 until childCount) {
            val dele = alturas.getOrElse(i) { 0 }
            getChildAt(i).visibility = if (dele > 0) VISIBLE else INVISIBLE
            getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dele, MeasureSpec.EXACTLY)
            )
        }
    }

    override fun onLayout(mudou: Boolean, esquerda: Int, topo: Int, direita: Int, base: Int) {
        var y = 0
        for (i in 0 until childCount) {
            val dele = alturas.getOrElse(i) { 0 }
            getChildAt(i).layout(0, y, direita - esquerda, y + dele)
            if (dele > 0) y += dele + vao
        }
        if (!congelada) aoMedir?.invoke()
    }

    companion object {
        /** Entre um widget e outro, em dp. */
        const val VAO = 14
    }
}
