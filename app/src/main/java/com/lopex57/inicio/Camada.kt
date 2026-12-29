package com.lopex57.inicio

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.FrameLayout

/** Fica por cima da tela. Enquanto some, deixa os toques passarem para o que está embaixo. */
class Camada(context: Context, atributos: AttributeSet?) : FrameLayout(context, atributos) {
    var recebeToques = false

    override fun dispatchTouchEvent(toque: MotionEvent): Boolean = recebeToques && super.dispatchTouchEvent(toque)
}
