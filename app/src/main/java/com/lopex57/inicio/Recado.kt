package com.lopex57.inicio

import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView

/**
 * Um recado curto dentro da própria tela. Quando algo mudou de lugar, ele traz "Voltar
 * atrás". Some sozinho, e só existe um por vez.
 */
class Recado {
    private val espera = Handler(Looper.getMainLooper())
    private val sumir = Runnable { esconder() }
    private var atual: View? = null

    /** [onde] é o recado.xml da tela que está aberta. */
    fun mostrar(onde: View, texto: String, voltarAtras: (() -> Unit)?) {
        esconder()
        atual = onde
        val botao = onde.findViewById<View>(R.id.recado_voltar)
        botao.visibility = if (voltarAtras != null) View.VISIBLE else View.GONE
        botao.setOnClickListener {
            esconder()
            voltarAtras?.invoke()
        }
        onde.visibility = View.VISIBLE
        onde.findViewById<TextView>(R.id.recado_texto).text = texto
        espera.postDelayed(sumir, DURACAO)
    }

    fun esconder() {
        espera.removeCallbacks(sumir)
        atual?.visibility = View.GONE
        atual = null
    }

    private companion object {
        const val DURACAO = 6000L
    }
}
