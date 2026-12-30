package com.lopex57.inicio

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * O que aparece se o launcher falhar: o erro, para copiar, e os aplicativos, para o celular
 * continuar em uso. É montada só com o básico do Android e não usa nada das outras telas,
 * porque o defeito pode estar em qualquer uma delas.
 */
class Socorro : Activity() {
    private lateinit var coluna: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        coluna = LinearLayout(this)
        coluna.orientation = LinearLayout.VERTICAL
        coluna.setPadding(dp(28), dp(28), dp(28), dp(28))
        val rolagem = ScrollView(this)
        rolagem.fitsSystemWindows = true
        rolagem.setBackgroundColor(Color.BLACK)
        rolagem.addView(coluna)
        setContentView(rolagem)
        mostrar(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        mostrar(intent)
    }

    private fun mostrar(pedido: Intent?) {
        val erro = pedido?.getStringExtra(ERRO).orEmpty()
        coluna.removeAllViews()
        texto(getString(R.string.socorro_titulo), 24f)
        texto(getString(R.string.socorro_texto), 16f)
        val copiar = botao(getString(R.string.socorro_copiar)) { }
        copiar.setOnClickListener {
            getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("erro", erro))
            copiar.setText(R.string.socorro_copiado)
        }
        botao(getString(R.string.socorro_tentar)) {
            abrir(Intent(this, MainActivity::class.java))
            finish()
        }
        botao(getString(R.string.socorro_outra)) { abrir(Intent(Settings.ACTION_HOME_SETTINGS)) }

        texto(getString(R.string.aplicativos), 20f)
        val lancaveis = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(lancaveis, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(packageManager).toString() to it.activityInfo }
            .sortedBy { it.first.lowercase() }
            .forEach { (nome, dono) ->
                botao(nome) {
                    abrir(Intent(lancaveis).setClassName(dono.packageName, dono.name))
                }
            }

        texto(erro, 12f)
    }

    private fun abrir(pedido: Intent) {
        try {
            startActivity(pedido.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: RuntimeException) {
            // Um aplicativo que não abre não pode derrubar também esta tela.
        }
    }

    private fun texto(conteudo: String, tamanho: Float): TextView {
        val vista = TextView(this)
        vista.text = conteudo
        vista.textSize = tamanho
        vista.setTextColor(Color.WHITE)
        vista.setPadding(0, dp(14), 0, dp(6))
        coluna.addView(vista)
        return vista
    }

    private fun botao(nome: String, acao: () -> Unit): TextView = texto(nome, 18f).also { vista ->
        vista.minHeight = dp(48)
        vista.setOnClickListener { acao() }
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        const val ERRO = "erro"
    }
}
