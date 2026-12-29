package com.lopex57.inicio

import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimation

/**
 * Faz o que está na base da tela subir e descer junto com o teclado. Só do Android 11 em
 * diante, que conta a cada quadro onde o teclado está; antes, a troca é de uma vez.
 */
class Teclado(private val raiz: View, private val base: () -> List<View>) :
    WindowInsetsAnimation.Callback(DISPATCH_MODE_STOP) {
    private var antes = 0

    override fun onPrepare(animacao: WindowInsetsAnimation) {
        antes = raiz.paddingBottom
    }

    override fun onStart(animacao: WindowInsetsAnimation, limites: WindowInsetsAnimation.Bounds): WindowInsetsAnimation.Bounds {
        por(antes)
        return limites
    }

    override fun onProgress(bordas: WindowInsets, animacoes: List<WindowInsetsAnimation>): WindowInsets {
        por(bordas.getInsets(WindowInsets.Type.ime() or WindowInsets.Type.systemBars()).bottom)
        return bordas
    }

    override fun onEnd(animacao: WindowInsetsAnimation) = por(raiz.paddingBottom)

    /** A tela já está montada para o fim do movimento: falta só esta diferença. */
    private fun por(borda: Int) {
        for (vista in base()) vista.translationY = (raiz.paddingBottom - borda).toFloat()
    }
}
