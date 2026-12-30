package com.lopex57.inicio

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.view.View

/** Mostra de novo o que outra vista está mostrando, para um widget ficar por cima da sombra. */
open class Espelho(context: Context, private val original: View) : View(context) {
    override fun onDraw(tela: Canvas) = original.draw(tela)
}

/** O mesmo, só com algumas partes de uma vista e uma [moldura] em volta delas: o relógio ou a previsão. */
class EspelhoDePartes(
    context: Context,
    inteira: View,
    private val partes: List<View>,
    private val moldura: Drawable,
    private val folga: Int
) : Espelho(context, inteira) {
    override fun onDraw(tela: Canvas) {
        for (parte in partes) {
            tela.save()
            tela.translate(parte.left.toFloat(), parte.top.toFloat())
            parte.draw(tela)
            tela.restore()
        }
        moldura.setBounds(
            partes.minOf { it.left } - folga, partes.minOf { it.top } - folga / 2,
            partes.maxOf { it.right } + folga, partes.maxOf { it.bottom } + folga / 2
        )
        moldura.draw(tela)
    }
}
