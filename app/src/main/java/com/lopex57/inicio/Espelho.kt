package com.lopex57.inicio

import android.content.Context
import android.graphics.Canvas
import android.view.View

/** Mostra de novo o que outra vista está mostrando, para um widget ficar por cima da sombra. */
class Espelho(context: Context, private val original: View) : View(context) {
    override fun onDraw(tela: Canvas) = original.draw(tela)
}
