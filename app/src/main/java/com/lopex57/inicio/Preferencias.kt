package com.lopex57.inicio

import android.content.Context

/** O que fica salvo no celular: o início e suas pastas, ícones trocados e a previsão do tempo. */
class Preferencias(context: Context) {
    private val dados = context.getSharedPreferences("inicio", Context.MODE_PRIVATE)

    /** Os itens e as pastas do início. Nulo enquanto nunca foram definidos. */
    var arrumacao: Arrumacao?
        get() = Arrumacao.ler(dados.getString("favoritos", null), dados.getString("pastas", null))
        set(valor) = dados.edit()
            .putString("favoritos", valor?.guardarItens())
            .putString("pastas", valor?.guardarPastas())
            .apply()

    /** Verdadeiro depois que o gesto de arrastar foi usado pela primeira vez. */
    var conheceOGesto: Boolean
        get() = dados.getBoolean("conhece_gesto", false)
        set(valor) = dados.edit().putBoolean("conhece_gesto", valor).apply()

    var dispensouFundoPreto: Boolean
        get() = dados.getBoolean("dispensou_fundo", false)
        set(valor) = dados.edit().putBoolean("dispensou_fundo", valor).apply()

    /** A cidade da previsão, nula até ser escolhida. */
    var cidade: Cidade?
        get() = Cidade.ler(dados.getString("cidade", null))
        set(valor) = dados.edit().putString("cidade", valor?.guardar()).apply()

    /** A última resposta do Open-Meteo que deu certo, como veio. */
    var previsao: String?
        get() = dados.getString("previsao", null)
        set(valor) = dados.edit().putString("previsao", valor).apply()

    var previsaoBuscadaEm: Long?
        get() = dados.getLong("previsao_em", -1L).takeIf { it >= 0 }
        set(valor) = dados.edit().putLong("previsao_em", valor ?: -1L).apply()

    var previsaoTentadaEm: Long?
        get() = dados.getLong("previsao_tentada", -1L).takeIf { it >= 0 }
        set(valor) = dados.edit().putLong("previsao_tentada", valor ?: -1L).apply()

    var vitrine: Vitrine
        get() = Vitrine.ler(dados.getString("widgets", null))
        set(valor) = dados.edit().putString("widgets", valor.guardar()).apply()

    /** O relógio e a previsão já vêm no início, mas podem ser removidos. */
    fun removido(proprio: Proprio): Boolean = dados.getBoolean("sem_" + proprio.name.lowercase(), false)

    fun remover(proprio: Proprio, sim: Boolean) = dados.edit().putBoolean("sem_" + proprio.name.lowercase(), sim).apply()

    /** O widget que ainda espera a resposta de uma tela do Android ou do aplicativo dele. */
    var widgetPendente: Widget?
        get() = Vitrine.ler(dados.getString("widget_pendente", null)).widgets.firstOrNull()
        set(valor) = dados.edit().putString("widget_pendente", valor?.let { Vitrine(listOf(it)).guardar() }).apply()

    /** Verdadeiro depois de uma falha do launcher, até os widgets serem ligados de novo. */
    var widgetsDesligados: Boolean
        get() = dados.getBoolean(WIDGETS_DESLIGADOS, false)
        set(valor) = dados.edit().putBoolean(WIDGETS_DESLIGADOS, valor).apply()

    /** Quantas vezes a dica dos widgets ainda aparece. */
    var dicasDeWidget: Int
        get() = dados.getInt("dicas_de_widget", 10)
        set(valor) = dados.edit().putInt("dicas_de_widget", valor).apply()

    /** O desenho escolhido para um aplicativo, pela chave, ou para uma pasta, pelo código. */
    fun desenho(de: String): Desenho? = Desenho.porCodigo(dados.getString("desenho:$de", null))

    fun salvarDesenho(de: String, desenho: Desenho?) =
        dados.edit().putString("desenho:$de", desenho?.name).apply()

    companion object {
        private const val WIDGETS_DESLIGADOS = "widgets_desligados"

        /** Grava na hora, porque o processo está para ser encerrado. */
        fun desligarWidgets(context: Context) {
            context.getSharedPreferences("inicio", Context.MODE_PRIVATE).edit().putBoolean(WIDGETS_DESLIGADOS, true).commit()
        }
    }
}
