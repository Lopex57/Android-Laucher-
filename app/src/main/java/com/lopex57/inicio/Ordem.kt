package com.lopex57.inicio

import android.view.MotionEvent
import android.view.VelocityTracker
import kotlin.math.hypot

/**
 * Segurar um item do início e continuar arrastando muda a ordem. Enquanto o dedo não anda,
 * valem as opções; quando anda, o item se solta e acompanha.
 */
class Ordem(
    private val fileira: Fileira,
    private val folga: Int,
    /** Prepara a tela e devolve quanto os outros itens aparecem agora. */
    private val aoComecar: (MotionEvent) -> Float,
    private val aoTrocar: () -> Unit,
    private val aoTerminar: (List<String>) -> Unit
) {
    private val rastreador = VelocityTracker.obtain()
    private var segurado: String? = null
    private var dedo = 0
    private var x = 0f
    private var y = 0f

    /** Este item está sendo segurado e pode mudar de lugar. */
    fun oferecer(chave: String) {
        segurado = chave
    }

    /** Verdadeiro se o toque é deste gesto e não deve seguir para o que está embaixo. */
    fun tratar(toque: MotionEvent): Boolean {
        when (toque.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                segurado = null
                dedo = toque.getPointerId(0)
                x = toque.x
                y = toque.y
                rastreador.clear()
                rastreador.addMovement(toque)
            }
            MotionEvent.ACTION_MOVE -> {
                rastreador.addMovement(toque)
                val i = toque.findPointerIndex(dedo)
                if (i >= 0 && !fileira.arrastando) comecar(toque, i)
                if (i >= 0 && fileira.arrastando && fileira.levar(toque.getY(i) - y)) aoTrocar()
            }
            MotionEvent.ACTION_POINTER_UP -> if (toque.getPointerId(toque.actionIndex) == dedo) return terminar()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return terminar()
        }
        return fileira.arrastando
    }

    private fun comecar(toque: MotionEvent, i: Int) {
        val chave = segurado ?: return
        if (hypot(toque.getX(i) - x, toque.getY(i) - y) <= folga) return
        segurado = null
        // Conta a partir daqui, para o item não começar com um salto.
        y = toque.getY(i)
        fileira.pegar(chave, aoComecar(toque))
    }

    private fun terminar(): Boolean {
        segurado = null
        if (!fileira.arrastando) return false
        rastreador.computeCurrentVelocity(1000)
        aoTerminar(fileira.soltar(rastreador.getYVelocity(dedo)))
        return true
    }
}
