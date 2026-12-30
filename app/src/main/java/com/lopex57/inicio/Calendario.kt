package com.lopex57.inicio

import android.graphics.Typeface
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/**
 * O calendário que abre ao tocar no horário. Um círculo branco marca hoje, um ponto cheio
 * marca os feriados e um vazado, as outras datas (veja Datas.kt).
 *
 * As vistas dos dias são sempre as mesmas: trocar de mês só muda o que está escrito nelas.
 */
class Calendario(
    private val vista: View,
    private val folga: Int,
    private val alturaDoDia: Int,
    private val comum: Typeface,
    private val forte: Typeface,
    private val inflar: (Int, ViewGroup) -> View,
    private val cidade: () -> Cidade?
) {
    private class Celula(val vista: View) {
        val numero: TextView = vista.findViewById(R.id.dia_numero)
        val ponto: View = vista.findViewById(R.id.dia_ponto)
    }

    private val folha = vista.findViewById<View>(R.id.calendario_folha)
    private val mesEscrito = vista.findViewById<TextView>(R.id.calendario_mes)
    private val anoEscrito = vista.findViewById<TextView>(R.id.calendario_ano)
    private val botaoHoje = vista.findViewById<View>(R.id.calendario_hoje)
    private val semanas = vista.findViewById<ViewGroup>(R.id.calendario_dias)
    private val rolagem = vista.findViewById<View>(R.id.calendario_rolagem)
    private val linhas = vista.findViewById<ViewGroup>(R.id.calendario_datas)
    private val celulas = ArrayList<Celula>()
    private val branco = vista.context.getColor(R.color.texto)
    private val suave = vista.context.getColor(R.color.texto_suave)
    private val preto = vista.context.getColor(R.color.fundo)
    private val densidade = vista.resources.displayMetrics.density

    private var hoje = LocalDate.now()
    private var mes = YearMonth.from(hoje)
    private var escolhido: LocalDate? = null
    private var datas: List<Data> = emptyList()

    private val movimento = Movimento(::pintar)
    private val abertura = Mola()

    /** Quanto a folha está fora do lugar, em pontos. */
    private val desliza = Mola(precisao = 0.5f)
    private val passo = 48 * densidade

    /** O mês que entra quando a folha de agora terminar de sair, e o lado de onde ele vem. */
    private var proximo: YearMonth? = null
    private var lado = 0

    private val rastreador = VelocityTracker.obtain()
    private val lugar = IntArray(2)
    private var x = 0f
    private var y = 0f
    private var esperando = false
    private var arrastando = false

    var aberto = false
        private set

    init {
        vista.findViewById<View>(R.id.calendario_antes).setOnClickListener { ir(mes.minusMonths(1)) }
        vista.findViewById<View>(R.id.calendario_depois).setOnClickListener { ir(mes.plusMonths(1)) }
        botaoHoje.setOnClickListener { ir(YearMonth.from(hoje)) }
    }

    /** Monta os dias, uma vez só. Fora da hora do toque, para ele não esperar. */
    fun preparar() {
        if (celulas.isNotEmpty()) return
        val lado = minOf((40 * densidade).toInt(), alturaDoDia)
        repeat(6) {
            val semana = inflar(R.layout.item_semana, semanas) as ViewGroup
            semana.layoutParams.height = alturaDoDia
            semanas.addView(semana)
            for (i in 0 until semana.childCount) {
                val celula = Celula(semana.getChildAt(i))
                celula.numero.layoutParams.width = lado
                celula.numero.layoutParams.height = lado
                (celula.ponto.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin =
                    (alturaDoDia - lado) / 2 + (lado * 0.15f).toInt()
                celulas += celula
            }
        }
    }

    fun abrir() {
        preparar()
        aberto = true
        hoje = LocalDate.now()
        proximo = null
        desliza.encaixar(0f)
        mostrar(YearMonth.from(hoje))
        vista.visibility = View.VISIBLE
        movimento.ir(abertura, 1f, 0.38f)
        pintar()
    }

    /** Devolve verdadeiro se ele estava aberto. */
    fun fechar(comMovimento: Boolean): Boolean {
        val estava = aberto
        aberto = false
        esperando = false
        arrastando = false
        if (comMovimento) movimento.ir(abertura, 0f, 0.3f) else abertura.encaixar(0f)
        pintar()
        return estava
    }

    /** Chamado a cada minuto: depois da meia-noite, o círculo muda de dia. */
    fun conferirDia() {
        if (!aberto || LocalDate.now() == hoje) return
        hoje = LocalDate.now()
        preencher()
    }

    // ---------- Trocar de mês ----------

    private fun ir(novo: YearMonth) {
        if (!aberto) return
        // Toques seguidos: o que ainda ia entrar já conta, para nenhum se perder.
        val atual = proximo ?: mes
        val destino = if (novo == mes.minusMonths(1)) atual.minusMonths(1)
        else if (novo == mes.plusMonths(1)) atual.plusMonths(1)
        else novo
        if (proximo != null) mostrar(atual)
        lado = if (destino > atual) 1 else -1
        proximo = destino
        movimento.ir(desliza, -lado * passo * 1.25f, 0.2f)
    }

    private fun mostrar(novo: YearMonth) {
        mes = novo
        proximo = null
        escolhido = null
        datas = datasDoMes(mes.year, mes.monthValue, cidade())
        preencher()
    }

    /**
     * Arrastar para o lado troca de mês. Verdadeiro se o toque é deste gesto e não deve
     * seguir para o que está embaixo.
     */
    fun tratar(toque: MotionEvent, aoComecar: () -> Unit): Boolean {
        when (toque.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                x = toque.x
                y = toque.y
                arrastando = false
                esperando = aberto && contem(vista, toque)
                rastreador.clear()
                rastreador.addMovement(toque)
            }
            MotionEvent.ACTION_MOVE -> {
                rastreador.addMovement(toque)
                val dx = toque.x - x
                val dy = toque.y - y
                if (esperando && (abs(dx) > folga || abs(dy) > folga)) {
                    esperando = false
                    if (abs(dx) > abs(dy)) {
                        proximo?.let { mostrar(it) }
                        arrastando = true
                        aoComecar()
                    }
                }
                if (arrastando) {
                    desliza.encaixar(elastico(dx, passo))
                    pintar()
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> esperando = false
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                esperando = false
                if (!arrastando) return false
                arrastando = false
                soltar(toque)
                return true
            }
        }
        return arrastando
    }

    private fun soltar(toque: MotionEvent) {
        rastreador.computeCurrentVelocity(1000)
        val dx = toque.x - x
        val impulso = rastreador.xVelocity
        val longe = abs(dx) > 56 * densidade || abs(impulso) > 400 * densidade && impulso * dx > 0
        if (toque.actionMasked == MotionEvent.ACTION_UP && longe) ir(if (dx < 0) mes.plusMonths(1) else mes.minusMonths(1))
        else movimento.ir(desliza, 0f, 0.3f)
    }

    /** Verdadeiro se o toque começa nas datas e elas não cabem todas: então ele as rola. */
    fun rola(toque: MotionEvent): Boolean = aberto && linhas.height > rolagem.height && contem(rolagem, toque)

    private fun contem(parte: View, toque: MotionEvent): Boolean {
        parte.getLocationInWindow(lugar)
        return toque.y >= lugar[1] && toque.y < lugar[1] + parte.height
    }

    // ---------- Desenho ----------

    private fun preencher() {
        mesEscrito.text = MESES[mes.monthValue - 1]
        anoEscrito.text = mes.year.toString()
        botaoHoje.visibility = if (mes == YearMonth.from(hoje)) View.GONE else View.VISIBLE
        val vao = vaoDoMes(mes.year, mes.monthValue)
        val quantas = semanasDoMes(mes.year, mes.monthValue)
        for (i in 0 until semanas.childCount) semanas.getChildAt(i).visibility = if (i < quantas) View.VISIBLE else View.GONE
        for ((i, celula) in celulas.withIndex()) {
            val numero = i - vao + 1
            val existe = numero in 1..mes.lengthOfMonth()
            celula.vista.visibility = if (existe) View.VISIBLE else View.INVISIBLE
            if (existe) preencher(celula, mes.atDay(numero), i % 7 >= 5)
        }

        linhas.removeAllViews()
        for (data in datas) {
            val linha = inflar(R.layout.item_data, linhas)
            linha.findViewById<TextView>(R.id.data_dia).text = data.dia.dayOfMonth.toString()
            linha.findViewById<TextView>(R.id.data_dia).typeface = forte
            linha.findViewById<TextView>(R.id.data_nome).text = data.nome
            linha.findViewById<TextView>(R.id.data_tipo).text = legenda(data)
            linhas.addView(linha)
        }
        if (datas.isEmpty()) {
            val linha = inflar(R.layout.item_data, linhas)
            linha.findViewById<View>(R.id.data_dia).visibility = View.GONE
            val nome = linha.findViewById<TextView>(R.id.data_nome)
            nome.setText(R.string.sem_datas)
            nome.setTextColor(suave)
            linhas.addView(linha)
        }
        rolagem.scrollTo(0, 0)
        destacar()
    }

    private fun legenda(data: Data): String = when {
        data.tipo == Tipo.CIDADE -> cidade()?.nome.orEmpty()
        vista.resources.configuration.screenWidthDp < 430 -> data.tipo.curto
        else -> data.tipo.nome
    }

    private fun preencher(celula: Celula, dia: LocalDate, fimDeSemana: Boolean) {
        val doDia = datas.filter { it.dia == dia }
        val feriado = doDia.any { it.feriado }
        val eHoje = dia == hoje
        val numero = celula.numero
        numero.text = dia.dayOfMonth.toString()
        numero.typeface = if (eHoje || feriado) forte else comum
        numero.setTextColor(if (eHoje) preto else if (fimDeSemana && !feriado) suave else branco)
        // Com um ponto embaixo, o número sobe um pouco.
        numero.setPadding(0, 0, 0, if (doDia.isEmpty()) 0 else (6 * densidade).toInt())
        celula.ponto.visibility = if (doDia.isEmpty()) View.GONE else View.VISIBLE
        celula.ponto.setBackgroundResource(when {
            feriado -> if (eHoje) R.drawable.ponto_cheio_hoje else R.drawable.ponto_cheio
            else -> if (eHoje) R.drawable.ponto_vazado_hoje else R.drawable.ponto_vazado
        })
        celula.vista.contentDescription = "${dia.dayOfMonth} de ${MESES[dia.monthValue - 1].lowercase()}" +
            (if (eHoje) ", hoje" else "") + doDia.joinToString("") { ", ${it.nome}" }
        celula.vista.setOnClickListener {
            if (!aberto) return@setOnClickListener
            escolhido = dia.takeIf { it != escolhido }
            destacar()
        }
    }

    /** O dia tocado ganha um contorno. Se ele tiver uma data, as outras ficam apagadas. */
    private fun destacar() {
        val vao = vaoDoMes(mes.year, mes.monthValue)
        for ((i, celula) in celulas.withIndex()) {
            val numero = i - vao + 1
            celula.numero.setBackgroundResource(when {
                numero !in 1..mes.lengthOfMonth() -> 0
                mes.atDay(numero) == hoje -> R.drawable.dia_hoje
                mes.atDay(numero) == escolhido -> R.drawable.dia_escolhido
                else -> 0
            })
        }
        val temData = datas.any { it.dia == escolhido }
        for ((i, data) in datas.withIndex()) linhas.getChildAt(i).alpha = if (!temData || data.dia == escolhido) 1f else 0.35f
    }

    private fun pintar() {
        // A folha que saía já sumiu: a nova entra pelo outro lado.
        if (proximo != null && !arrastando && abs(desliza.x) >= passo && desliza.x * lado < 0) {
            proximo?.let { mostrar(it) }
            desliza.encaixar(lado * passo)
            movimento.ir(desliza, 0f, 0.36f)
        }
        folha.translationX = desliza.x
        folha.alpha = 1f - trecho(abs(desliza.x), 0f, passo)

        val quanto = abertura.x.coerceIn(0f, 1f)
        // Só aparece depois que os itens do início saíram, para nada se cruzar.
        vista.alpha = trecho(quanto, 0.3f, 0.9f)
        vista.translationY = -20 * densidade * (1f - quanto)
        if (!aberto && quanto == 0f) vista.visibility = View.GONE
    }
}
