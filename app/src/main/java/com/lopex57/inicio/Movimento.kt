package com.lopex57.inicio

import android.animation.ValueAnimator
import android.os.SystemClock
import android.view.Choreographer

/**
 * Leva as [Mola]s de uma parte da tela para o ritmo do celular: a cada quadro elas andam
 * um pouco e [pintar] põe as vistas no lugar. Com tudo parado, não gasta nada.
 *
 * Com as animações do celular desligadas, cada mola vai direto para o destino.
 */
class Movimento(private val pintar: () -> Unit) : Choreographer.FrameCallback {
    private val quadros = Choreographer.getInstance()
    private val andando = LinkedHashSet<Mola>()
    private var rodando = false
    private var ultimo = 0L

    fun ir(mola: Mola, destino: Float, tempo: Float, freio: Float = 1f, velocidade: Float = mola.velocidade) {
        if (!ValueAnimator.areAnimatorsEnabled()) mola.encaixar(destino)
        else {
            mola.ir(destino, tempo, freio, velocidade)
            if (!mola.parada) andando += mola
        }
        if (rodando) return
        rodando = true
        // O mesmo relógio dos quadros da tela.
        ultimo = SystemClock.uptimeMillis() * 1_000_000L
        quadros.postFrameCallback(this)
    }

    override fun doFrame(agora: Long) {
        // Depois de um engasgo o movimento segue de onde estava, em vez de saltar.
        val tempo = ((agora - ultimo) / 1e9f).coerceIn(0f, 0.034f)
        ultimo = agora
        for (mola in andando) mola.passar(tempo)
        andando.removeAll { it.parada }
        rodando = andando.isNotEmpty()
        // Quem pinta pode começar outro movimento, que já pede o próprio quadro.
        val segue = rodando
        pintar()
        if (segue) quadros.postFrameCallback(this)
    }
}
