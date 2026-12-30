package com.lopex57.inicio

import android.animation.ValueAnimator
import android.os.SystemClock
import android.view.Choreographer
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.ListView

/**
 * Liga a [Gaveta] ao Android: recebe os toques, acompanha os quadros da tela e
 * põe a tela inicial e a lista no lugar.
 *
 * Durante o movimento só mudam a posição e a transparência, que a placa de vídeo
 * aplica sem medir nem montar as telas de novo. Por isso a tela escondida fica
 * INVISIBLE, já montada, e não GONE.
 */
class Transicao(
    private val inicio: View,
    private val busca: View,
    /** A lista que está à mostra: a completa ou a dos resultados. */
    private val qualLista: () -> ListView,
    private val cancelarToque: (MotionEvent) -> Unit,
    private val aoComecar: () -> Unit,
    private val aoParar: (aberta: Boolean, comDedo: Boolean) -> Unit
) : Gaveta.Lista, Choreographer.FrameCallback {
    private val regras = ViewConfiguration.get(inicio.context)
    private val densidade = inicio.resources.displayMetrics.density
    private val curso = CURSO * densidade
    private val gaveta = Gaveta(curso, regras.scaledTouchSlop.toFloat(), IMPULSO * densidade, this)
    private val quadros = Choreographer.getInstance()
    private val rastreador = VelocityTracker.obtain()
    private val lugar = IntArray(2)

    private val lista: ListView
        get() = qualLista()

    private var dedo = 0
    private var arrastando = false
    private var comDedo = false
    private var reservaDeCima = 0
    private var reservaDeBaixo = 0

    /** Verdadeiro na lista de aplicativos ou a caminho dela. */
    val aberta: Boolean
        get() = gaveta.aberta

    init {
        // Os itens não se sobrepõem, então dá para mudar a transparência sem uma
        // cópia da tela inteira a cada quadro.
        inicio.forceHasOverlappingRendering(false)
        busca.forceHasOverlappingRendering(false)
        posicionar()
    }

    /**
     * As faixas que o Android usa para os gestos dele: início e recentes embaixo,
     * notificações em cima. O launcher não disputa os toques que começam ali.
     */
    fun reservar(cima: Int, baixo: Int) {
        reservaDeCima = cima
        reservaDeBaixo = baixo
    }

    /** Verdadeiro se o toque moveu as telas e não deve seguir para o que está embaixo. */
    fun tratar(toque: MotionEvent, livre: Boolean): Boolean {
        val agora = toque.eventTime * NANOS
        when (toque.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dedo = toque.getPointerId(0)
                arrastando = false
                rastreador.clear()
                rastreador.addMovement(toque)
                if (livre && !reservado(toque)) comecarToque(toque)
            }
            MotionEvent.ACTION_MOVE -> {
                rastreador.addMovement(toque)
                val indice = toque.findPointerIndex(dedo)
                if (indice >= 0 && gaveta.mover(toque.getX(indice), toque.getY(indice), agora)) {
                    if (!arrastando) {
                        arrastando = true
                        cancelarToque(toque)
                        comecar()
                    }
                    posicionar()
                }
            }
            // Um segundo dedo antes do arrasto: não é este gesto.
            MotionEvent.ACTION_POINTER_DOWN -> if (!arrastando) gaveta.cancelar(agora)
            MotionEvent.ACTION_POINTER_UP -> if (toque.getPointerId(toque.actionIndex) == dedo) {
                val outro = if (toque.actionIndex == 0) 1 else 0
                dedo = toque.getPointerId(outro)
                gaveta.trocarDeDedo(toque.getY(outro))
            }
            MotionEvent.ACTION_UP -> {
                rastreador.addMovement(toque)
                rastreador.computeCurrentVelocity(1000, regras.scaledMaximumFlingVelocity.toFloat())
                gaveta.soltar(rastreador.getYVelocity(dedo), agora)
                return largar()
            }
            MotionEvent.ACTION_CANCEL -> {
                gaveta.cancelar(agora)
                return largar()
            }
        }
        return arrastando
    }

    /** O dedo que está na tela passou a valer para outra coisa, como a barrinha de opções. */
    fun desistir() = gaveta.cancelar(instante())

    /** Vai até uma das telas: com movimento, ou de uma vez se ninguém está olhando. */
    fun irPara(aberta: Boolean, comMovimento: Boolean) {
        comDedo = false
        if (comMovimento) {
            gaveta.irPara(aberta, instante())
            comecar()
            seguir()
        } else {
            gaveta.encaixar(aberta)
            parar()
        }
    }

    /** Some com as duas telas, para dar lugar a uma das outras. */
    fun esconder() {
        inicio.visibility = View.INVISIBLE
        busca.visibility = View.INVISIBLE
    }

    override val noTopo: Boolean
        get() = !lista.canScrollList(-1)

    override fun rolar(pontos: Int) = lista.scrollListBy(pontos)

    override fun lancar(velocidade: Int) = lista.fling(velocidade)

    override fun doFrame(agora: Long) {
        gaveta.quadro(agora)
        posicionar()
        if (gaveta.parada) parar() else quadros.postFrameCallback(this)
    }

    private fun comecarToque(toque: MotionEvent) {
        val vinha = !gaveta.parada
        lista.getLocationInWindow(lugar)
        val naLista = toque.y >= lugar[1] && toque.y < lugar[1] + lista.height
        arrastando = gaveta.tocar(toque.x, toque.y, naLista)
        when {
            arrastando -> quadros.removeFrameCallback(this)
            vinha -> parar()
        }
    }

    private fun largar(): Boolean {
        val movia = arrastando
        arrastando = false
        if (movia) {
            comDedo = true
            seguir()
        }
        return movia
    }

    private fun comecar() {
        inicio.visibility = View.VISIBLE
        busca.visibility = View.VISIBLE
        aoComecar()
    }

    /** Termina o movimento sozinha ou, com as animações do celular desligadas, de uma vez. */
    private fun seguir() {
        quadros.removeFrameCallback(this)
        if (!ValueAnimator.areAnimatorsEnabled()) gaveta.encaixar(gaveta.aberta)
        posicionar()
        if (gaveta.parada) parar() else quadros.postFrameCallback(this)
    }

    private fun parar() {
        quadros.removeFrameCallback(this)
        posicionar()
        inicio.visibility = if (aberta) View.INVISIBLE else View.VISIBLE
        busca.visibility = if (aberta) View.VISIBLE else View.INVISIBLE
        aoParar(aberta, comDedo)
    }

    /**
     * As duas telas andam junto com o dedo. Uma some antes de a outra aparecer,
     * nos mesmos pontos do launcher do Android, para os nomes não se embolarem.
     */
    private fun posicionar() {
        val parte = gaveta.abertura / curso
        inicio.translationY = -gaveta.abertura
        inicio.alpha = 1f - trecho(parte, 0f, 0.42f)
        busca.translationY = curso - gaveta.abertura
        busca.alpha = trecho(parte, 0.38f, 0.8f)
    }

    /** O mesmo relógio dos toques e dos quadros da tela. */
    private fun instante(): Long = SystemClock.uptimeMillis() * NANOS

    private fun reservado(toque: MotionEvent): Boolean =
        toque.y < reservaDeCima || toque.y >= inicio.rootView.height - reservaDeBaixo

    private companion object {
        /** A mesma distância usada pelo launcher do Android, em dp. */
        const val CURSO = 300

        /** Velocidade que já conta como impulso, em dp por segundo. */
        const val IMPULSO = 400

        const val NANOS = 1_000_000L
    }
}
