package com.lopex57.inicio

import android.app.Activity
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.util.Date
import java.util.Locale

/** A tela inicial. As seis telas ficam aqui; a [Transicao] move as duas primeiras. */
class MainActivity : Activity() {
    private enum class Tela { INICIO, BUSCA, TROCAR, CIDADE, PASTA, WIDGETS }

    private lateinit var preferencias: Preferencias
    private lateinit var catalogo: Catalogo
    private lateinit var fundoPreto: FundoPreto
    private lateinit var transicao: Transicao
    private lateinit var recentes: Recentes
    private lateinit var clima: Clima
    private lateinit var opcoes: Opcoes
    private lateinit var formulario: Formulario
    private lateinit var fileira: Fileira
    private lateinit var pastaNaLista: PastaNaLista
    private lateinit var calendario: Calendario
    private lateinit var widgets: Widgets
    private lateinit var escolhaDeWidget: EscolhaDeWidget
    private lateinit var ordem: Ordem
    private lateinit var letras: Letras
    private lateinit var aperto: Aperto
    private val recado = Recado()
    private lateinit var letraFina: Typeface
    private lateinit var letra: Typeface
    private lateinit var letraMedia: Typeface
    private lateinit var letraForte: Typeface

    private lateinit var campo: EditText
    private lateinit var hora: TextView
    private lateinit var data: TextView
    private lateinit var espaco: View
    private lateinit var previa: ImageView
    private lateinit var lista: ListView
    private lateinit var achados: ListView
    private lateinit var limpar: View
    private lateinit var faixa: View
    private lateinit var tempoIcone: ImageView
    private lateinit var tempoAgora: TextView
    private lateinit var tempoMaxima: TextView
    private lateinit var tempoMinima: TextView
    private lateinit var tempoToque: View
    private lateinit var tempoDias: View
    private lateinit var tempoLinhas: LinearLayout
    private lateinit var campoCidade: EditText
    private lateinit var vazioCidade: TextView

    /** A tela que aparece por cima das outras, de uma vez: trocar ícone, cidade, pasta ou widget. */
    private var sobreposta: Tela? = null
    private var linhasQueCabem = 5
    private var cidades: List<Cidade> = emptyList()
    private val atraso = Handler(Looper.getMainLooper())
    private var todos: List<App> = emptyList()

    /** O que aparece na lista: as pastas, um vão e os aplicativos que não estão em nenhuma. */
    private var entradas: List<Entrada> = emptyList()

    /** Os resultados da busca, do pior para o melhor, que fica embaixo, junto do campo. */
    private var filtrados: List<Entrada> = emptyList()
    private var buscando = false
    private var tecladoAberto = false
    private var arrumacao = Arrumacao(emptyList(), emptyList())

    /** Onde o último toque começou, para as opções do espaço vazio saírem dali. */
    private var alturaDoDedo = 0
    private var avisouDosWidgets = false

    /** O código da pasta que está aberta no início, no lugar dos itens dele. */
    private var pastaAberta: String? = null

    /** O aplicativo que está trocando de ícone ou, se for uma pasta, o que fazer com o escolhido. */
    private var appEmTroca: App? = null
    private var aoEscolherParaPasta: ((Desenho?) -> Unit)? = null

    /** A escolha do ícone foi aberta pela tela de criar a pasta, e volta para ela. */
    private var trocaNaPasta = false
    private var desenhoEscolhido: Desenho? = null
    private var logotipoGrande: Bitmap? = null

    private val listaDeApps = ListaDeApps { entradas }
    private val listaDeAchados = ListaDeApps(resultados = true) { filtrados }
    private val gradeDeDesenhos = GradeDeDesenhos()
    private val gradeDaPasta = GradeDaPasta()
    private val listaDeCidades = ListaDeCidades()

    /** De 0, com a lista completa, a 1, com os resultados da busca. */
    private val troca = Mola()
    private val movimentoDaBusca = Movimento { pintarBusca() }

    /** O início termina de chegar quando você volta de um aplicativo. */
    private val chegada = Mola(1f)
    private val movimentoDaChegada = Movimento { pintarChegada() }

    /** O Android avisa a cada minuto, e só enquanto a tela inicial está visível. */
    private val relogio = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = atualizarRelogio()
    }

    // ---------- Ciclo de vida ----------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferencias = Preferencias(this)
        preferencias.arrumacao?.let { arrumacao = it }
        fundoPreto = FundoPreto(this)
        recentes = Recentes(this) { abrirNoSistema(it, R.string.nao_abriu) }
        clima = Clima(preferencias) { mostrarTempo() }
        letraFina = carregarLetra(300)
        letra = carregarLetra(400)
        letraMedia = carregarLetra(500)
        letraForte = carregarLetra(700)

        setContentView(R.layout.tela)
        aplicarLetra(findViewById<View>(R.id.raiz))
        ajustarBordas()
        prepararInicio()
        prepararWidgets()
        prepararTempo()
        prepararCidade()
        prepararBusca()
        prepararTransicao()
        prepararTroca()
        prepararPastas()
        prepararToques()

        catalogo = Catalogo(
            applicationContext,
            primeiros = { preferencias.arrumacao?.apps.orEmpty() },
            aoMudar = { apps -> receberApps(apps) }
        )
        catalogo.iniciar()
    }

    /** Só quando a tela esteve escondida: na primeira vez não há de onde chegar. */
    override fun onRestart() {
        super.onRestart()
        chegada.encaixar(0f)
        movimentoDaChegada.ir(chegada, 1f, 0.42f)
        pintarChegada()
    }

    private fun pintarChegada() {
        val inicio = findViewById<View>(R.id.inicio)
        inicio.scaleX = 0.94f + 0.06f * chegada.x
        inicio.scaleY = inicio.scaleX
    }

    override fun onStart() {
        super.onStart()
        val filtro = IntentFilter(Intent.ACTION_TIME_TICK)
        filtro.addAction(Intent.ACTION_TIME_CHANGED)
        filtro.addAction(Intent.ACTION_TIMEZONE_CHANGED)
        registerReceiver(relogio, filtro)
        atualizarRelogio()
        widgets.ouvir()
        if (preferencias.dicasDeWidget > 0) preferencias.dicasDeWidget--
        acomodarWidgets(comMovimento = false)
    }

    override fun onResume() {
        super.onResume()
        atualizarAvisos()
    }

    override fun onStop() {
        unregisterReceiver(relogio)
        aperto.esquecer()
        opcoes.fechar(comMovimento = false)
        recado.esconder()
        fecharDias()
        fecharCalendario(comMovimento = false)
        fecharPasta(comMovimento = false)
        mostrar(Tela.INICIO, comMovimento = false)
        widgets.parar()
        super.onStop()
    }

    override fun onDestroy() {
        catalogo.encerrar()
        clima.encerrar()
        escolhaDeWidget.encerrar()
        super.onDestroy()
    }

    /** Chamado quando o botão ou gesto de início é usado com o launcher já aberto. */
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        opcoes.fechar()
        widgets.terminarAjuste()
        if (tela == Tela.INICIO) fecharDias()
        fecharCalendario(comMovimento = tela == Tela.INICIO)
        fecharPasta(comMovimento = tela == Tela.INICIO)
        mostrar(Tela.INICIO)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (opcoes.fechar() || widgets.terminarAjuste()) return
        when (tela) {
            Tela.TROCAR, Tela.PASTA -> voltar()
            Tela.BUSCA -> if (!fecharPastaDaLista()) mostrar(Tela.INICIO)
            Tela.CIDADE, Tela.WIDGETS -> mostrar(Tela.INICIO)
            // Sem nada aberto no início, não há para onde voltar.
            Tela.INICIO -> if (!fecharCalendario() && !fecharPasta() && !fecharDias() && !ehPadrao()) super.onBackPressed()
        }
    }

    // ---------- Início ----------

    private fun prepararInicio() {
        hora = findViewById<TextView>(R.id.hora)
        data = findViewById<TextView>(R.id.data)
        val cabecalho = findViewById<View>(R.id.cabecalho)
        fileira = Fileira(
            findViewById<FrameLayout>(R.id.favoritos),
            inflar = { inflar(R.layout.item_favorito, findViewById<ViewGroup>(R.id.favoritos)) },
            aoPintar = { cabecalho.alpha = it }
        )
        espaco = findViewById<View>(R.id.espaco)
        espaco.setOnClickListener { if (!fecharCalendario()) fecharPasta() }
        espaco.isClickable = false
        hora.typeface = letraFina
        calendario = Calendario(
            findViewById<View>(R.id.calendario),
            folga = ViewConfiguration.get(this).scaledTouchSlop,
            alturaDoDia = dp(alturaDoDia(resources.configuration.screenHeightDp)),
            comum = letra, forte = letraForte,
            inflar = { layout, pai -> inflar(layout, pai) },
            cidade = { clima.cidade }
        )
        findViewById<TextView>(R.id.calendario_mes).typeface = letraMedia
        findViewById<TextView>(R.id.calendario_hoje).typeface = letraMedia
        hora.setOnClickListener { if (!fecharCalendario()) abrirCalendario() }
        data.setOnClickListener { if (!fecharCalendario()) abrirCalendario() }
        for (vista in listOf(hora, data)) vista.setOnLongClickListener {
            abrirOpcoesDo(Proprio.RELOGIO)
            true
        }
        findViewById<View>(R.id.definir_padrao).setOnClickListener { pedirParaSerPadrao() }
        findViewById<View>(R.id.dica).setOnClickListener { mostrar(Tela.BUSCA) }
        findViewById<View>(R.id.dispensar_fundo).setOnClickListener {
            preferencias.dispensouFundoPreto = true
            atualizarAvisos()
        }
        findViewById<View>(R.id.fundo_preto).setOnClickListener {
            findViewById<View>(R.id.aviso_fundo).visibility = View.GONE
            fundoPreto.aplicar { deuCerto ->
                if (!deuCerto) Toast.makeText(this, R.string.fundo_falhou, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Um aviso por vez: primeiro virar a tela inicial, depois o fundo preto. */
    private fun atualizarAvisos() {
        val antes = avisosAMostra()
        val padrao = ehPadrao()
        val oferecerFundo = padrao && !preferencias.dispensouFundoPreto && fundoPreto.podeOferecer()
        findViewById<View>(R.id.definir_padrao).visibility = if (padrao) View.GONE else View.VISIBLE
        findViewById<View>(R.id.aviso_fundo).visibility = if (oferecerFundo) View.VISIBLE else View.GONE

        // Some depois do primeiro uso, mas fica para quem usa o leitor de tela,
        // porque nesse caso o gesto não chega ao launcher.
        val leitorDeTela = getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled
        val mostrarDica = leitorDeTela || !preferencias.conheceOGesto
        findViewById<View>(R.id.dica).visibility = if (mostrarDica) View.VISIBLE else View.GONE
        // Em telas baixas, a altura das linhas depende de quantos avisos há embaixo delas.
        if (avisosAMostra() != antes) montarInicio()
    }

    private fun atualizarRelogio() {
        val agora = Date()
        val formatoDaHora = if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm"
        hora.text = DateFormat.format(formatoDaHora, agora)
        val idioma = Locale.getDefault()
        val formatoDaData = DateFormat.getBestDateTimePattern(idioma, "EEEEdMMMM")
        data.text = DateFormat.format(formatoDaData, agora).toString()
            .replaceFirstChar { it.titlecase(idioma) }
        calendario.conferirDia()
        // A cada minuto: a cor do sol acompanha a hora, e a previsão é buscada de hora em hora.
        if (preferencias.removido(Proprio.PREVISAO)) return
        mostrarTempo()
        clima.talvezBuscar()
    }

    // ---------- Calendário ----------

    /** Fica no lugar dos itens do início, que voltam quando ele fecha. */
    private fun abrirCalendario() {
        fecharDias()
        recado.esconder()
        pastaAberta = null
        calendario.abrir()
        montarInicio(comMovimento = true)
    }

    /** Devolve verdadeiro se ele estava aberto. */
    private fun fecharCalendario(comMovimento: Boolean = true): Boolean {
        if (!calendario.fechar(comMovimento)) return false
        montarInicio(comMovimento)
        return true
    }

    // ---------- Widgets ----------

    private fun prepararWidgets() {
        widgets = Widgets(
            this,
            findViewById<FrameLayout>(R.id.lugar_dos_widgets),
            ViewConfiguration.get(this).scaledTouchSlop,
            preferencias,
            aoSegurar = { id, vista, toque ->
                cancelarToque(toque)
                vista.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                abrirOpcoesDoWidget(id, vista)
            },
            aoEntrar = {
                mostrar(Tela.INICIO)
                acomodarWidgets(comMovimento = false)
            },
            avisar = { mostrarRecado(getString(it)) }
        )
        findViewById<View>(R.id.widgets_voltar).setOnClickListener { mostrar(Tela.INICIO) }
        findViewById<TextView>(R.id.widgets_titulo).typeface = letraMedia
        escolhaDeWidget = EscolhaDeWidget(
            findViewById<View>(R.id.escolha_de_widget),
            inflar = { layout, pai -> inflar(layout, pai) },
            media = letraMedia,
            proprios = {
                Proprio.values().filter { preferencias.removido(it) }.map {
                    it to getString(if (it == Proprio.RELOGIO) R.string.widget_relogio else R.string.widget_previsao)
                }
            },
            amostra = { proprio, pai -> amostra(proprio, pai) },
            aoTrazer = {
                removerProprio(it, false)
                mostrar(Tela.INICIO)
            },
            aoEscolher = { widgets.adicionar(it) }
        )
        espaco.setOnLongClickListener {
            if (!widgets.visiveis || !widgets.existem) return@setOnLongClickListener false
            preferencias.dicasDeWidget = 0
            val opcao = if (widgets.desligados) Opcao(R.drawable.ic_atualizar, R.string.widget_religar) { widgets.religar() }
            else Opcao(R.drawable.ic_mais, R.string.adicionar_widget) { mostrar(Tela.WIDGETS) }
            segurar(espaco, View(this), listOf(opcao), chave = null, ponto = alturaDoDedo)
            acomodarWidgets(comMovimento = false)
            true
        }
    }

    /** Eles dão lugar a uma pasta, ao calendário e aos próximos dias. */
    private fun acomodarWidgets(comMovimento: Boolean) {
        val livre = pastaAberta == null && !calendario.aberto && tempoDias.visibility != View.VISIBLE
        widgets.mostrar(livre, comMovimento)
        val podeAdicionar = livre && widgets.existem
        espaco.importantForAccessibility =
            if (podeAdicionar) View.IMPORTANT_FOR_ACCESSIBILITY_YES else View.IMPORTANT_FOR_ACCESSIBILITY_NO
        // Um aviso por vez, e só até a pessoa conhecer o gesto: quem não quer widgets fica com o início limpo.
        val comDica = podeAdicionar && preferencias.dicasDeWidget > 0 && widgets.vitrine.widgets.isEmpty() && quantosAvisos() == 0
        findViewById<View>(R.id.dica_dos_widgets).visibility = if (comDica) View.VISIBLE else View.GONE
    }

    // O relógio e a previsão já vêm no início, mas também podem sair.

    /** Com um só, ele fica no lugar de sempre. Sem nenhum, os outros widgets sobem. */
    private fun arrumarCabecalho() {
        val comRelogio = !preferencias.removido(Proprio.RELOGIO)
        val comPrevisao = !preferencias.removido(Proprio.PREVISAO)
        for (vista in partes(Proprio.RELOGIO)) vista.visibility = if (comRelogio) View.VISIBLE else View.INVISIBLE
        for (vista in partes(Proprio.PREVISAO) + tempoToque) vista.visibility = if (comPrevisao) View.VISIBLE else View.INVISIBLE
        findViewById<View>(R.id.cabecalho).visibility = if (comRelogio || comPrevisao) View.VISIBLE else View.GONE
    }

    private fun partes(proprio: Proprio): List<View> =
        if (proprio == Proprio.RELOGIO) listOf(hora, data)
        else listOf(tempoIcone, tempoAgora, findViewById<View>(R.id.tempo_extremos))

    private fun removerProprio(proprio: Proprio, sim: Boolean) {
        // O calendário abre pelo relógio, e os próximos dias, pela previsão.
        fecharCalendario()
        fecharDias()
        preferencias.remover(proprio, sim)
        arrumarCabecalho()
        atualizarRelogio()
    }

    private fun abrirOpcoesDo(proprio: Proprio) {
        val relogio = proprio == Proprio.RELOGIO
        val lista = ArrayList<Opcao?>()
        if (relogio) lista += Opcao(R.drawable.ic_recentes, R.string.widget_recentes) { recentes.explicar() }
        lista += Opcao(R.drawable.ic_mais, R.string.widget_outro) { mostrar(Tela.WIDGETS) }
        lista += null
        lista += Opcao(R.drawable.ic_excluir, R.string.widget_remover) {
            removerProprio(proprio, true)
            mostrarRecado(getString(if (relogio) R.string.relogio_removido else R.string.previsao_removida)) { removerProprio(proprio, false) }
        }
        val cabecalho = findViewById<View>(R.id.cabecalho)
        val copia = EspelhoDePartes(this, cabecalho, partes(proprio), getDrawable(R.drawable.moldura)!!, dp(12))
        segurar(cabecalho, copia, lista, chave = null, aDireita = !relogio)
        copia.background = null
    }

    private fun amostra(proprio: Proprio, pai: ViewGroup): View {
        if (proprio == Proprio.RELOGIO) return inflar(R.layout.amostra_relogio, pai).also {
            (it as TextView).text = hora.text
            it.typeface = letraFina
        }
        val previsao = inflar(R.layout.amostra_previsao, pai)
        val quadro = if (clima.cidade != null) clima.quadro() else null
        previsao.findViewById<ImageView>(R.id.icone).setImageResource(quadro?.let { recurso(it.figura) } ?: R.drawable.tempo_sol_dia)
        val grau = previsao.findViewById<TextView>(R.id.nome)
        grau.text = quadro?.agora?.let { "$it°" } ?: "--°"
        grau.typeface = letraFina
        return previsao
    }

    private fun abrirOpcoesDoWidget(id: Int, vista: View) {
        val widget = widgets.widget(id) ?: return
        val lista = ArrayList<Opcao?>()
        lista += Opcao(R.drawable.ic_contraste, if (widget.colorido) R.string.widget_preto_e_branco else R.string.widget_cores) { widgets.trocarCor(id) }
        lista += Opcao(R.drawable.ic_altura, R.string.widget_tamanho_mudar) { widgets.ajustar(id) }
        if (widgets.temAjustes(id)) lista += Opcao(R.drawable.desenho_ajustes, R.string.widget_ajustes) { widgets.abrirAjustes(id) }
        lista += Opcao(R.drawable.ic_mais, R.string.widget_outro) { mostrar(Tela.WIDGETS) }
        lista += null
        lista += Opcao(R.drawable.ic_excluir, R.string.widget_remover) {
            val antes = widgets.remover(id)
            mostrarRecado(getString(R.string.widget_removido)) { widgets.desfazer(antes) }
        }
        val copia = Espelho(this, vista)
        segurar(vista, copia, lista, chave = null)
        widgets.colorir(copia, widget)
        copia.background = null
        copia.foreground = getDrawable(R.drawable.moldura)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onActivityResult(codigo: Int, resultado: Int, dados: Intent?) {
        if (!widgets.responder(codigo, resultado == RESULT_OK)) super.onActivityResult(codigo, resultado, dados)
    }

    // ---------- Previsão do tempo ----------

    private fun prepararTempo() {
        tempoIcone = findViewById<ImageView>(R.id.tempo_icone)
        tempoAgora = findViewById<TextView>(R.id.tempo_agora)
        tempoMaxima = findViewById<TextView>(R.id.tempo_maxima)
        tempoMinima = findViewById<TextView>(R.id.tempo_minima)
        tempoToque = findViewById<View>(R.id.tempo_toque)
        tempoDias = findViewById<View>(R.id.tempo_dias)
        tempoLinhas = findViewById<LinearLayout>(R.id.tempo_linhas)
        tempoAgora.typeface = letraFina
        tempoToque.setOnClickListener {
            if (clima.cidade == null) mostrar(Tela.CIDADE)
            else if (!fecharDias()) abrirDias()
        }
        tempoToque.setOnLongClickListener {
            abrirOpcoesDo(Proprio.PREVISAO)
            true
        }
        arrumarCabecalho()
        findViewById<View>(R.id.tempo_cidade).setOnClickListener { mostrar(Tela.CIDADE) }
        findViewById<View>(R.id.tempo_credito).setOnClickListener {
            abrirNoSistema(Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com")), R.string.nao_abriu)
        }
    }

    /** O desenho, a temperatura de agora e a máxima e a mínima de hoje, ao lado do relógio. */
    private fun mostrarTempo() {
        val cidade = clima.cidade
        val quadro = if (cidade != null) clima.quadro() else null
        val branco = getColor(R.color.texto)
        val suave = getColor(R.color.texto_suave)
        val abertos = tempoDias.visibility == View.VISIBLE
        val acao = if (abertos) "Toque para fechar os próximos dias." else "Toque para ver os próximos dias."
        when {
            cidade == null -> {
                tempoIcone.setImageResource(R.drawable.tempo_vazio)
                tempoAgora.text = ""
                tempoMaxima.text = getString(R.string.escolher_cidade)
                tempoMaxima.setTextColor(suave)
                tempoMinima.text = ""
                tempoToque.contentDescription = "Previsão do tempo. Toque para escolher a cidade."
            }
            quadro == null -> {
                tempoIcone.setImageResource(R.drawable.tempo_vazio)
                tempoAgora.text = "--°"
                tempoAgora.setTextColor(suave)
                tempoMaxima.text = ""
                tempoMinima.text = ""
                tempoToque.contentDescription = "Previsão do tempo em ${cidade.nome}, indisponível agora. $acao"
            }
            else -> {
                tempoIcone.setImageResource(recurso(quadro.figura))
                tempoAgora.text = quadro.agora?.let { "$it°" } ?: "--°"
                tempoAgora.setTextColor(if (quadro.agora != null) branco else suave)
                tempoMaxima.text = "${quadro.maxima}°"
                tempoMaxima.setTextColor(branco)
                tempoMinima.text = "${quadro.minima}°"
                val agora = quadro.agora?.let { ", $it graus agora" } ?: ""
                tempoToque.contentDescription = "Previsão do tempo em ${cidade.nome}: " +
                    "${quadro.ceu.dito(quadro.luz)}$agora, máxima de ${quadro.maxima} e mínima de ${quadro.minima}. $acao"
            }
        }
        if (abertos) preencherDias(quadro)
    }

    /** Os próximos dias abrem no espaço vazio abaixo da data, sem empurrar a lista. */
    private fun abrirDias() {
        // Eles e uma pasta não cabem juntos. As linhas e os avisos voltam quando ela fecha,
        // e só vão para a tela depois, então a conta usa a altura que cada um vai ter.
        recado.esconder()
        fecharCalendario()
        fecharPasta()
        tempoDias.visibility = View.VISIBLE
        acomodarWidgets(comMovimento = false)
        ajustarAltura()
        val inicio = findViewById<View>(R.id.inicio)
        val ocupado = inicio.paddingTop + findViewById<View>(R.id.cabecalho).height + fileira.total +
            avisosAMostra() * dp(48) + inicio.paddingBottom
        val rodape = dp(20 + 8 + 48)
        linhasQueCabem = if (inicio.height == 0) 5 else ((inicio.height - ocupado - rodape) / dp(44)).coerceIn(0, 5)
        mostrarTempo()
    }

    /** Devolve verdadeiro se os próximos dias estavam abertos. */
    private fun fecharDias(): Boolean {
        if (tempoDias.visibility != View.VISIBLE) return false
        tempoDias.visibility = View.GONE
        acomodarWidgets(comMovimento = true)
        ajustarAltura()
        mostrarTempo()
        return true
    }

    private fun preencherDias(quadro: Quadro?) {
        tempoLinhas.removeAllViews()
        val proximos = quadro?.proximos.orEmpty().take(linhasQueCabem)
        for (dia in proximos) {
            val linha = inflar(R.layout.item_dia, tempoLinhas)
            linha.findViewById<TextView>(R.id.dia_nome).text = dia.nome
            linha.findViewById<ImageView>(R.id.dia_icone).setImageResource(recurso(dia.figura))
            linha.findViewById<TextView>(R.id.dia_maxima).text = "${dia.maxima}°"
            linha.findViewById<TextView>(R.id.dia_minima).text = "${dia.minima}°"
            linha.contentDescription = "${dia.nome}: ${dia.ceu.nome}, máxima de ${dia.maxima} e mínima de ${dia.minima}"
            tempoLinhas.addView(linha)
        }
        findViewById<View>(R.id.tempo_indisponivel).visibility =
            if (proximos.isEmpty() && linhasQueCabem > 0) View.VISIBLE else View.GONE
        val nome = clima.cidade?.nome.orEmpty()
        findViewById<TextView>(R.id.tempo_cidade_nome).text = nome
        findViewById<View>(R.id.tempo_cidade).contentDescription = "Trocar a cidade, agora $nome"
    }

    private fun recurso(figura: Figura): Int = when (figura) {
        Figura.SOL_MANHA -> R.drawable.tempo_sol_manha
        Figura.SOL_DIA -> R.drawable.tempo_sol_dia
        Figura.SOL_TARDE -> R.drawable.tempo_sol_tarde
        Figura.SOLNUVEM_MANHA -> R.drawable.tempo_solnuvem_manha
        Figura.SOLNUVEM_DIA -> R.drawable.tempo_solnuvem_dia
        Figura.SOLNUVEM_TARDE -> R.drawable.tempo_solnuvem_tarde
        Figura.NUBLADO -> R.drawable.tempo_nublado
        Figura.NEBLINA -> R.drawable.tempo_neblina
        Figura.GAROA -> R.drawable.tempo_garoa
        Figura.CHUVA -> R.drawable.tempo_chuva
        Figura.RAIO -> R.drawable.tempo_raio
        Figura.NEVE -> R.drawable.tempo_neve
        Figura.LUA -> R.drawable.tempo_lua
        Figura.LUANUVEM -> R.drawable.tempo_luanuvem
    }

    /** Arredonda como o Android faz com as medidas das telas. */
    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density + 0.5f).toInt()

    // ---------- Escolher a cidade ----------

    private fun prepararCidade() {
        campoCidade = findViewById<EditText>(R.id.cidade_campo)
        vazioCidade = findViewById<TextView>(R.id.cidade_vazio)
        findViewById<View>(R.id.cidade_voltar).setOnClickListener { mostrar(Tela.INICIO) }
        campoCidade.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = agendarBuscaDeCidades()
        })
        // A tecla de buscar do teclado busca na hora, sem esperar.
        campoCidade.setOnEditorActionListener { _, _, _ ->
            atraso.removeCallbacks(buscarCidades)
            if (campoCidade.text.trim().length >= 2) buscarCidades.run()
            true
        }
        val lista = findViewById<ListView>(R.id.cidade_lista)
        lista.adapter = listaDeCidades
        lista.setOnItemClickListener { _, _, posicao, _ ->
            clima.escolher(cidades[posicao])
            mostrar(Tela.INICIO)
        }
    }

    /** Busca quando a pessoa para de digitar, para não fazer um pedido por letra. */
    private fun agendarBuscaDeCidades() {
        atraso.removeCallbacks(buscarCidades)
        if (campoCidade.text.trim().length < 2) {
            clima.esquecerBuscaDeCidades()
            mostrarCidades(emptyList(), aviso = null)
            return
        }
        atraso.postDelayed(buscarCidades, 400)
    }

    private val buscarCidades = Runnable {
        clima.buscarCidades(campoCidade.text.toString()) { encontradas ->
            if (sobreposta != Tela.CIDADE) return@buscarCidades
            mostrarCidades(
                encontradas.orEmpty(),
                aviso = if (encontradas == null) R.string.sem_internet else R.string.nenhuma_cidade
            )
        }
    }

    private fun mostrarCidades(lista: List<Cidade>, aviso: Int?) {
        cidades = lista
        listaDeCidades.notifyDataSetChanged()
        if (aviso != null) vazioCidade.setText(aviso)
        vazioCidade.visibility = if (lista.isEmpty() && aviso != null) View.VISIBLE else View.GONE
    }

    private fun entrarNaCidade() {
        campoCidade.setText("")
        mostrarCidades(emptyList(), aviso = null)
        campoCidade.requestFocus()
        campoCidade.post {
            getSystemService(InputMethodManager::class.java).showSoftInput(campoCidade, 0)
        }
    }

    private fun sairDaCidade() {
        atraso.removeCallbacks(buscarCidades)
        clima.esquecerBuscaDeCidades()
    }

    private inner class ListaDeCidades : BaseAdapter() {
        override fun getCount(): Int = cidades.size
        override fun getItem(posicao: Int): Any = cidades[posicao]
        override fun getItemId(posicao: Int): Long = posicao.toLong()
        override fun getView(posicao: Int, reaproveitada: View?, pai: ViewGroup?): View {
            val linha = reaproveitada ?: inflar(R.layout.item_cidade, pai)
            linha.findViewById<TextView>(R.id.cidade_nome).text = cidades[posicao].nome
            linha.findViewById<TextView>(R.id.cidade_regiao).text = cidades[posicao].regiao
            return linha
        }
    }

    // ---------- Itens do início e pastas ----------

    private fun prepararPastas() {
        opcoes = Opcoes(findViewById<Camada>(R.id.opcoes)) { layout, pai -> inflar(layout, pai) }
        formulario = Formulario(
            findViewById<View>(R.id.pasta),
            inflar = { layout, pai -> inflar(layout, pai) },
            desenharIcone = { vista, app -> desenharIcone(vista, app, preferencias.desenho(app.chave), app.logotipo?.naLista) },
            avisar = { mostrarRecado(it) }
        )
        findViewById<TextView>(R.id.pasta_titulo).typeface = letraMedia
        findViewById<TextView>(R.id.pasta_salvar).typeface = letraMedia
        for (lugar in intArrayOf(R.id.recado_inicio, R.id.recado_busca, R.id.recado_aberta, R.id.recado_pasta)) {
            findViewById<View>(lugar).findViewById<TextView>(R.id.recado_voltar).typeface = letraMedia
        }
        findViewById<View>(R.id.pasta_voltar).setOnClickListener { voltar() }
        findViewById<View>(R.id.pasta_salvar).setOnClickListener { salvarPasta() }
        findViewById<View>(R.id.pasta_icone).setOnClickListener { escolherIconeDoFormulario() }
    }

    private fun receberApps(apps: List<App>) {
        todos = apps
        if (preferencias.arrumacao == null && apps.isNotEmpty()) {
            val iniciais = FAVORITOS_INICIAIS.mapNotNull { desenho ->
                apps.firstOrNull { it.desenhoAutomatico == desenho }?.chave
            }
            arrumacao = Arrumacao(iniciais, emptyList())
            preferencias.arrumacao = arrumacao
        }
        montarInicio()
        montarLista()
        widgets.montar()
        if (widgets.desligados && !avisouDosWidgets) mostrarRecado(getString(R.string.widgets_desligados))
        avisouDosWidgets = true
        calendario.preparar()
        if (sobreposta == Tela.PASTA || sobreposta == Tela.TROCAR && trocaNaPasta) formulario.receber(todos)
    }

    /**
     * Os itens do início ou, com uma pasta aberta, os aplicativos dela no mesmo lugar.
     *
     * @param pasta a que está abrindo ou fechando agora, para os itens saírem dela
     */
    private fun montarInicio(comMovimento: Boolean = false, pasta: String? = null) {
        // Com um item no dedo, espera ele ser solto.
        if (fileira.arrastando) return
        val aberta = pastaAberta?.let { arrumacao.pasta(it) }
        pastaAberta = aberta?.codigo
        espaco.isClickable = aberta != null || calendario.aberto
        val avisos = findViewById<View>(R.id.avisos)
        val avisosAntes = if (avisos.visibility == View.VISIBLE) quantosAvisos() else 0
        avisos.visibility = if (aberta != null || calendario.aberto) View.GONE else View.VISIBLE

        acomodarWidgets(comMovimento)

        val porChave = todos.associateBy { it.chave }
        val itens = when {
            todos.isEmpty() || calendario.aberto -> emptyList()
            aberta != null -> itensDaPasta(aberta) { fecharPasta() }
            else -> arrumacao.itens.mapNotNull { chave ->
                arrumacao.pasta(chave)?.let { pasta -> itemDaPasta(pasta) { abrirPasta(pasta) } } ?: porChave[chave]?.let { itemDoAplicativo(it) }
            }
        }
        if (!calendario.aberto) fileira.altura = alturaDasLinhas(itens.size)
        fileira.mostrar(itens, comMovimento, pasta, abre = aberta != null, desceu = (avisosAntes - avisosAMostra()) * dp(48))
    }

    /** O cabeçalho, os aplicativos e o convite para pôr mais, no início ou na lista. */
    private fun itensDaPasta(pasta: Pasta, fechar: () -> Unit): List<Item> {
        val porChave = todos.associateBy { it.chave }
        return listOf(itemDoCabecalho(pasta, fechar)) +
            pasta.apps.mapNotNull { porChave[it] }.map { itemDoAplicativo(it) } +
            listOfNotNull(if (pasta.cheia) null else itemDeAdicionar(pasta))
    }

    private fun itemDoAplicativo(app: App) = Item(
        app.chave,
        preencher = { preencherLinha(it, app, app.logotipo?.noInicio) },
        tocar = { abrir(app, it) },
        segurar = { abrirOpcoes(app, it) }
    )

    private fun itemDaPasta(pasta: Pasta, tocar: (View) -> Unit) = Item(
        pasta.codigo,
        preencher = { preencherPasta(it, pasta) },
        tocar = tocar,
        segurar = { abrirOpcoes(pasta, it) }
    )

    /** Tem a chave da pasta, para a linha dela subir e virar o cabeçalho. */
    private fun itemDoCabecalho(pasta: Pasta, fechar: () -> Unit) = Item(
        pasta.codigo,
        papel = 1,
        preencher = { linha ->
            escreverNome(linha, pasta.nome, letraMedia)
            linha.findViewById<ImageView>(R.id.icone).setImageResource(R.drawable.ic_voltar)
            linha.contentDescription = getString(R.string.fechar_pasta, pasta.nome)
        },
        tocar = { fechar() }
    )

    private fun itemDeAdicionar(pasta: Pasta) = Item(
        ADICIONAR,
        preencher = { linha ->
            escreverNome(linha, getString(R.string.adicionar), letra)
            linha.findViewById<TextView>(R.id.nome).setTextColor(getColor(R.color.texto_suave))
            val icone = linha.findViewById<ImageView>(R.id.icone)
            icone.setImageResource(R.drawable.ic_mais)
            icone.alpha = 0.68f
        },
        tocar = { abrirFormulario(arrumacao.pasta(pasta.codigo) ?: pasta, null) }
    )

    private fun preencherPasta(linha: View, pasta: Pasta) {
        escreverNome(linha, pasta.nome, letra)
        linha.findViewById<ImageView>(R.id.icone).setImageResource(iconeDaPasta(pasta))
        linha.contentDescription = getString(R.string.uma_pasta, pasta.nome)
    }

    private fun escreverNome(linha: View, texto: String, com: Typeface) {
        val nome = linha.findViewById<TextView>(R.id.nome)
        nome.text = texto
        nome.typeface = com
    }

    /** Em telas baixas as linhas encolhem, para caber uma pasta cheia ou os próximos dias. */
    private fun alturaDasLinhas(quantas: Int): Int {
        val dosDias = if (tempoDias.visibility == View.VISIBLE) UM_DIA else 0
        return dp(alturaDaLinha(resources.configuration.screenHeightDp - 48 * avisosAMostra() - dosDias, quantas))
    }

    private fun ajustarAltura() {
        fileira.altura = alturaDasLinhas(fileira.quantos)
    }

    /** Com uma pasta ou o calendário abertos, eles dão lugar. */
    private fun avisosAMostra(): Int =
        if (pastaAberta != null || calendario.aberto) 0 else quantosAvisos()

    private fun quantosAvisos(): Int = AVISOS.count { findViewById<View>(it).visibility == View.VISIBLE }

    private fun iconeDaPasta(pasta: Pasta): Int =
        preferencias.desenho(pasta.codigo)?.naPasta ?: R.drawable.ic_pasta

    private fun abrirPasta(pasta: Pasta) {
        fecharDias()
        recado.esconder()
        pastaAberta = pasta.codigo
        montarInicio(comMovimento = true, pasta = pasta.codigo)
    }

    /** Devolve verdadeiro se havia uma pasta aberta. */
    private fun fecharPasta(comMovimento: Boolean = true): Boolean {
        val aberta = pastaAberta ?: return false
        pastaAberta = null
        montarInicio(comMovimento, pasta = aberta)
        return true
    }

    /** Sem os aplicativos que já foram desinstalados, para não ocuparem lugar. */
    private fun arrumacaoAtual(): Arrumacao = arrumacao.so(todos.map { it.chave }.toSet())

    private fun guardar(nova: Arrumacao) {
        recado.esconder()
        arrumacao = nova
        preferencias.arrumacao = nova
        montarInicio(comMovimento = tela == Tela.INICIO)
        montarLista()
    }

    /** Guarda e conta o que mudou, com a chance de voltar atrás. */
    private fun mudar(nova: Arrumacao, texto: String) {
        val antes = arrumacao
        val aberta = pastaAberta
        guardar(nova)
        mostrarRecado(texto) {
            if (tela == Tela.INICIO) pastaAberta = aberta
            guardar(antes)
        }
    }

    /** O recado aparece na tela que está aberta. */
    private fun mostrarRecado(texto: String, voltarAtras: (() -> Unit)? = null) {
        val lugar = when (tela) {
            Tela.PASTA -> R.id.recado_pasta
            Tela.BUSCA -> if (pastaNaLista.aberta != null) R.id.recado_aberta else R.id.recado_busca
            else -> R.id.recado_inicio
        }
        // No início ele usa o mesmo vazio dos próximos dias.
        if (lugar == R.id.recado_inicio) fecharDias()
        recado.mostrar(findViewById<View>(lugar), texto, voltarAtras)
    }

    // ---------- Criar e editar uma pasta ----------

    private fun abrirFormulario(pasta: Pasta?, origem: App?) {
        recado.esconder()
        formulario.abrir(pasta, pasta?.let { preferencias.desenho(it.codigo) }, origem, todos, arrumacao)
        mostrar(Tela.PASTA)
        findViewById<View>(R.id.pasta).requestFocus()
    }

    private fun salvarPasta() {
        val atual = arrumacaoAtual()
        val pasta = formulario.pasta
        val nova = if (pasta != null) atual.editar(pasta.codigo, formulario.nome, formulario.escolhidos)
        else atual.criar(formulario.nome, formulario.escolhidos, formulario.origem)
        val codigo = pasta?.codigo ?: nova.pastas.first { atual.pasta(it.codigo) == null }.codigo
        preferencias.salvarDesenho(codigo, formulario.desenho)
        guardar(nova)
        val criada = nova.pasta(codigo).takeIf { pasta == null }
        if (transicao.aberta) {
            if (criada != null) {
                campo.setText("")
                lista.setSelection(0)
            }
            mostrar(Tela.BUSCA)
            if (criada != null) mostrarRecado(getString(R.string.pasta_criada, criada.nome))
        } else {
            mostrar(Tela.INICIO)
            if (criada != null && codigo !in nova.itens) mostrarRecado(getString(R.string.pasta_criada_na_lista, criada.nome))
        }
    }

    // ---------- Lista de aplicativos ----------

    /** Uma linha da lista: um aplicativo, uma pasta ou, sem nenhum dos dois, o vão entre eles. */
    private class Entrada(val app: App? = null, val pasta: Pasta? = null) {
        val nomeDeBusca: String = app?.nomeDeBusca ?: simplificar(pasta?.nome.orEmpty())
        val grupo: String
            get() = if (app != null) letraDe(nomeDeBusca) else PASTAS
    }

    private fun montarLista() {
        val pastas = if (todos.isEmpty()) emptyList() else arrumacao.porNome.map { Entrada(pasta = it) }
        val soltos = arrumacao.soltos(todos.map { it.chave }).toSet()
        entradas = pastas + (if (pastas.isEmpty()) emptyList() else listOf(Entrada())) +
            todos.filter { it.chave in soltos }.map { Entrada(app = it) }
        listaDeApps.notifyDataSetChanged()
        letras.receber(entradas.map { it.grupo })
        filtrar()
        val aberta = pastaNaLista.aberta?.let { arrumacao.pasta(it) } ?: return
        val itens = itensDaPasta(aberta) { fecharPastaDaLista() }
        pastaNaLista.atualizar(itens, alturaNaLista(itens.size), comMovimento = tela == Tela.BUSCA)
    }

    private fun alturaNaLista(linhas: Int): Int = dp(alturaNaLista(resources.configuration.screenHeightDp, linhas))

    private fun tocar(entrada: Entrada, linha: View) {
        entrada.app?.let { abrir(it, linha) }
        entrada.pasta?.let { abrirPastaDaLista(it, linha) }
    }

    private fun segurar(entrada: Entrada, linha: View) {
        entrada.app?.let { abrirOpcoes(it, linha) }
        entrada.pasta?.let { abrirOpcoes(it, linha) }
    }

    private fun abrirPastaDaLista(pasta: Pasta, linha: View) {
        recado.esconder()
        val itens = itensDaPasta(pasta) { fecharPastaDaLista() }
        pastaNaLista.abrir(itemNaLista(pasta), itens, linha, alturaNaLista(itens.size))
        // Pelos resultados: a busca acaba, e a pasta volta para o alto da lista.
        if (buscando) {
            fecharBusca()
            lista.setSelection(0)
        } else esconderTeclado()
    }

    /** Devolve verdadeiro se havia uma pasta aberta na lista. */
    private fun fecharPastaDaLista(): Boolean {
        val codigo = pastaNaLista.aberta ?: return false
        recado.esconder()
        pastaNaLista.fechar(arrumacao.pasta(codigo)?.let { itemNaLista(it) }, linhaDaPasta(codigo))
        return true
    }

    private fun itemNaLista(pasta: Pasta) = itemDaPasta(pasta) { linha ->
        abrirPastaDaLista(arrumacao.pasta(pasta.codigo) ?: pasta, linha)
    }

    /** Nula se a pasta não estiver inteira na tela. */
    private fun linhaDaPasta(codigo: String): View? {
        val posicao = entradas.indexOfFirst { it.pasta?.codigo == codigo } + lista.headerViewsCount
        val linha = lista.getChildAt(posicao - lista.firstVisiblePosition) ?: return null
        return linha.takeIf { it.top >= 0 && it.bottom <= lista.height }
    }

    // ---------- Busca ----------

    private fun prepararBusca() {
        campo = findViewById<EditText>(R.id.campo)
        limpar = findViewById<View>(R.id.limpar)
        limpar.setOnClickListener { fecharBusca() }
        campo.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = filtrar()
        })
        // A tecla de confirmar do teclado abre o melhor resultado, que é o de baixo.
        campo.setOnEditorActionListener { vista, _, _ ->
            filtrados.lastOrNull()?.let { tocar(it, achados.getChildAt(achados.childCount - 1) ?: vista) }
            true
        }

        lista = findViewById<ListView>(R.id.lista)
        val titulo = inflar(R.layout.titulo_da_lista, lista)
        titulo.findViewById<TextView>(R.id.titulo_texto).typeface = letraMedia
        titulo.findViewById<View>(R.id.criar_na_lista).setOnClickListener { abrirFormulario(null, null) }
        lista.addHeaderView(titulo, null, false)
        lista.adapter = listaDeApps
        achados = findViewById<ListView>(R.id.achados)
        achados.adapter = listaDeAchados
        lista.setOnItemClickListener { _, linha, posicao, _ -> naLista(posicao)?.let { tocar(it, linha) } }
        lista.setOnItemLongClickListener { _, linha, posicao, _ ->
            naLista(posicao)?.let { segurar(it, linha) }
            true
        }
        achados.setOnItemClickListener { _, linha, posicao, _ -> tocar(filtrados[posicao], linha) }
        achados.setOnItemLongClickListener { _, linha, posicao, _ -> segurar(filtrados[posicao], linha); true }

        faixa = findViewById<View>(R.id.letras)
        val grande = findViewById<TextView>(R.id.letra_grande)
        grande.typeface = letraFina
        letras = Letras(
            findViewById<LinearLayout>(R.id.letras), grande, lista, titulo,
            novaLetra = { pai, nome ->
                if (nome == PASTAS) inflar(R.layout.item_letra_pasta, pai)
                else inflar(R.layout.item_letra, pai).also { (it as TextView).text = nome }
            },
            forte = letraForte, comum = letraMedia
        )
        pastaNaLista = PastaNaLista(
            findViewById<View>(R.id.aberta_na_lista), findViewById<View>(R.id.conteudo_da_busca), lista,
            aoTocarNoVazio = { fecharPastaDaLista() },
            inflar = { inflar(R.layout.item_app, findViewById<ViewGroup>(R.id.itens_da_aberta)) }
        )
    }

    /** O título da lista também conta como posição. */
    private fun naLista(posicao: Int): Entrada? = entradas.getOrNull(posicao - lista.headerViewsCount)

    private fun filtrar() {
        val texto = simplificar(campo.text.toString())
        // Quem está em uma pasta também aparece, e a própria pasta.
        val todas = todos.map { Entrada(app = it) } + arrumacao.porNome.map { Entrada(pasta = it) }
        filtrados = if (texto.isEmpty()) emptyList() else todas
            .map { it to notaDaBusca(it.nomeDeBusca, texto) }
            .filter { it.second >= 0 }
            .sortedBy { it.second }
            .map { it.first }
            .reversed()
        listaDeAchados.notifyDataSetChanged()
        findViewById<View>(R.id.vazio).visibility =
            if (filtrados.isEmpty() && texto.isNotEmpty()) View.VISIBLE else View.GONE
        if (buscando != texto.isNotEmpty()) {
            buscando = texto.isNotEmpty()
            movimentoDaBusca.ir(troca, if (buscando) 1f else 0f, 0.26f)
            pintarBusca()
        }
        atualizarCampo()
    }

    private fun fecharBusca() {
        esconderTeclado()
        campo.setText("")
        findViewById<View>(R.id.busca).requestFocus()
    }

    /** Uma lista some antes de a outra aparecer, para os nomes não se cruzarem. */
    private fun pintarBusca() {
        lista.alpha = 1f - trecho(troca.x, 0f, 0.5f)
        achados.alpha = trecho(troca.x, 0.4f, 1f)
        achados.visibility = if (buscando || troca.x > 0f) View.VISIBLE else View.GONE
        lista.visibility = if (buscando && lista.alpha == 0f) View.INVISIBLE else View.VISIBLE
    }

    /** Durante a busca, o × toma o lugar das letras. */
    private fun atualizarCampo() {
        val emUso = buscando || tecladoAberto
        limpar.visibility = if (emUso) View.VISIBLE else View.INVISIBLE
        faixa.visibility = if (emUso) View.INVISIBLE else View.VISIBLE
    }

    private inner class ListaDeApps(
        private val resultados: Boolean = false,
        private val entradas: () -> List<Entrada>
    ) : BaseAdapter() {
        override fun getCount(): Int = entradas().size
        override fun getItem(posicao: Int): Any = entradas()[posicao]
        override fun getItemId(posicao: Int): Long = posicao.toLong()
        override fun getViewTypeCount(): Int = 2
        override fun getItemViewType(posicao: Int): Int = if (isEnabled(posicao)) 0 else 1
        override fun areAllItemsEnabled(): Boolean = false
        override fun isEnabled(posicao: Int): Boolean = entradas().getOrNull(posicao).let { it == null || it.app != null || it.pasta != null }

        override fun getView(posicao: Int, reaproveitada: View?, pai: ViewGroup?): View {
            if (!isEnabled(posicao)) return reaproveitada ?: inflar(R.layout.item_vao, pai)
            val linha = reaproveitada ?: inflar(R.layout.item_app, pai)
            val app = entradas()[posicao].app
            val pasta = entradas()[posicao].pasta
            linha.contentDescription = null
            app?.let { preencherLinha(linha, it, it.logotipo?.noInicio) }
            pasta?.let { preencherPasta(linha, it) }
            linha.visibility = View.VISIBLE
            if (resultados) {
                val melhor = posicao == count - 1
                linha.background = if (melhor) getDrawable(R.drawable.capa) else null
                linha.findViewById<View>(R.id.ir).visibility = if (melhor) View.VISIBLE else View.GONE
                val dentroDe = app?.let { arrumacao.pastaDe(it.chave) }
                val onde = linha.findViewById<TextView>(R.id.onde)
                onde.text = dentroDe?.nome.orEmpty()
                onde.visibility = if (dentroDe != null) View.VISIBLE else View.GONE
            } else {
                linha.alpha = letras.forca(posicao)
                if (pasta != null && pasta.codigo == pastaNaLista.escondida) linha.visibility = View.INVISIBLE
            }
            return linha
        }
    }

    // ---------- Arrastar ----------

    private fun prepararTransicao() {
        transicao = Transicao(
            inicio = findViewById<View>(R.id.inicio),
            busca = findViewById<View>(R.id.busca),
            qualLista = { if (buscando) achados else lista },
            cancelarToque = { cancelarToque(it) },
            aoComecar = { esconderTeclado() },
            aoParar = { aberta, comDedo -> aoPararTransicao(aberta, comDedo) }
        )
    }

    private fun prepararToques() {
        val folga = ViewConfiguration.get(this).scaledTouchSlop
        aperto = Aperto(findViewById<ViewGroup>(R.id.raiz), folga, listaRolando = { tela == Tela.BUSCA && letras.rolando })
        ordem = Ordem(
            fileira, folga,
            aoComecar = { toque ->
                val claridade = opcoes.claridade
                cancelarToque(toque)
                aperto.esquecer()
                recado.esconder()
                opcoes.fechar(comMovimento = false)
                claridade
            },
            aoTrocar = { espaco.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) },
            aoTerminar = { chaves ->
                if (chaves != arrumacaoAtual().itens) {
                    arrumacao = arrumacaoAtual().ordenar(chaves)
                    preferencias.arrumacao = arrumacao
                }
                // Refaz as linhas só se algo mudou enquanto o item estava no dedo.
                montarInicio(comMovimento = true)
            }
        )
    }

    /**
     * No início, arrastar para cima abre os aplicativos. Na lista, puxar para
     * baixo a partir do topo volta. Os outros toques seguem o caminho normal.
     */
    override fun dispatchTouchEvent(toque: MotionEvent): Boolean {
        if (toque.actionMasked == MotionEvent.ACTION_DOWN) alturaDoDedo = toque.y.toInt() - findViewById<View>(R.id.raiz).paddingTop
        if (ordem.tratar(toque)) return true
        if (widgets.tratar(toque, livre = tela == Tela.INICIO && !opcoes.abertas)) return true
        if (tela == Tela.INICIO && !opcoes.abertas && calendario.tratar(toque) { largarToque(toque) }) return true
        val livre = sobreposta == null && !opcoes.abertas && pastaNaLista.aberta == null && !letras.contem(toque) &&
            !calendario.rola(toque) && !widgets.rola(toque)
        val moveu = transicao.tratar(toque, livre)
        if (moveu) aperto.soltar() else aperto.tratar(toque)
        return moveu || super.dispatchTouchEvent(toque)
    }

    /** Avisa ao item tocado que virou arrasto, para ele não abrir nem mostrar opções. */
    private fun cancelarToque(toque: MotionEvent) {
        val cancelamento = MotionEvent.obtain(toque)
        cancelamento.action = MotionEvent.ACTION_CANCEL
        super.dispatchTouchEvent(cancelamento)
        cancelamento.recycle()
    }

    /** O dedo passou a arrastar o calendário: ninguém mais responde a ele. */
    private fun largarToque(toque: MotionEvent) {
        cancelarToque(toque)
        transicao.desistir()
        aperto.soltar()
    }

    /** O que dá trabalho fica para depois do movimento, com a tela já escondida. */
    private fun aoPararTransicao(aberta: Boolean, comDedo: Boolean) {
        if (!aberta) {
            pastaNaLista.encerrar()
            if (campo.text.isNotEmpty()) campo.setText("")
            troca.encaixar(0f)
            pintarBusca()
            letras.encerrar()
            if (lista.canScrollList(-1)) lista.setSelection(0)
            return
        }
        fecharCalendario(comMovimento = false)
        fecharPasta(comMovimento = false)
        // O teclado só abre ao tocar no campo, para a lista aparecer inteira.
        findViewById<View>(R.id.busca).requestFocus()
        if (comDedo && !preferencias.conheceOGesto) {
            preferencias.conheceOGesto = true
            atualizarAvisos()
        }
    }

    private fun esconderTeclado() {
        val foco = currentFocus as? EditText ?: return
        val teclado = getSystemService(InputMethodManager::class.java)
        teclado.hideSoftInputFromWindow(foco.windowToken, 0)
    }

    // ---------- Opções ao segurar ----------

    private fun abrirOpcoes(app: App, linha: View) {
        val naPasta = arrumacao.pastaDe(app.chave) != null
        val lista = ArrayList<Opcao?>()
        if (naPasta) {
            lista += Opcao(R.drawable.ic_pasta_menos, R.string.opcao_tirar_da_pasta) { tirarDaPasta(app) }
        } else {
            lista += Opcao(R.drawable.ic_pasta_mais, R.string.opcao_por_em_pasta) { escolherPasta(app) }
            lista += if (app.chave in arrumacao.itens) Opcao(R.drawable.ic_casa, R.string.opcao_tirar_do_inicio) { tirarDoInicio(app.chave, app.nome) }
            else Opcao(R.drawable.ic_casa, R.string.opcao_por_no_inicio) { porNoInicio(app.chave, app.nome) }
        }
        lista += Opcao(R.drawable.ic_lapis, R.string.opcao_trocar) { trocarIcone(app) }
        lista += null
        lista += Opcao(R.drawable.ic_atualizar, R.string.opcao_atualizar) { atualizar(app) }
        if (app.podeExcluir) lista += Opcao(R.drawable.ic_excluir, R.string.opcao_excluir) { excluir(app) }

        val copia = inflar(if (tela == Tela.INICIO) R.layout.item_favorito else R.layout.item_app, null)
        preencherLinha(copia, app, app.logotipo?.noInicio)
        segurar(linha, copia, lista, app.chave.takeIf { tela == Tela.INICIO && !naPasta })
    }

    private fun abrirOpcoes(pasta: Pasta, linha: View) {
        val copia = inflar(if (tela == Tela.INICIO) R.layout.item_favorito else R.layout.item_app, null)
        preencherPasta(copia, pasta)
        segurar(linha, copia, listOf(
            Opcao(R.drawable.ic_lapis, R.string.opcao_trocar) { trocarIcone(pasta) },
            Opcao(R.drawable.ic_lista, R.string.opcao_editar_pasta) { abrirFormulario(pasta, null) },
            if (pasta.codigo in arrumacao.itens) Opcao(R.drawable.ic_casa, R.string.opcao_tirar_do_inicio) { tirarDoInicio(pasta.codigo, pasta.nome) }
            else Opcao(R.drawable.ic_casa, R.string.opcao_por_no_inicio) { porNoInicio(pasta.codigo, pasta.nome) },
            null,
            Opcao(R.drawable.ic_pasta_fora, R.string.opcao_desfazer_pasta) {
                mudar(arrumacaoAtual().desfazer(pasta.codigo), getString(R.string.pasta_desfeita, pasta.nome))
            }
        ), pasta.codigo.takeIf { tela == Tela.INICIO })
    }

    /** Mostra as opções. Com uma [chave], continuar arrastando muda o item de lugar. */
    private fun segurar(linha: View, copia: View, lista: List<Opcao?>, chave: String?, ponto: Int? = null, aDireita: Boolean = false) {
        transicao.desistir()
        aperto.soltar()
        opcoes.mostrar(linha, copia, lista, ponto, aDireita)
        chave?.let { ordem.oferecer(it) }
    }

    private fun porNoInicio(item: String, nome: String) {
        val nova = arrumacaoAtual().porNoInicio(item)
        if (nova == null) mostrarRecado(getString(R.string.cheio))
        else mudar(nova, getString(R.string.foi_para_inicio, nome))
    }

    private fun tirarDoInicio(item: String, nome: String) =
        mudar(arrumacaoAtual().tirarDoInicio(item), getString(R.string.saiu_do_inicio, nome))

    private fun tirarDaPasta(app: App) {
        val nova = arrumacaoAtual().tirarDaPasta(app.chave, paraOInicio = tela == Tela.INICIO)
        val noInicio = app.chave in nova.itens
        mudar(nova, getString(if (noInicio) R.string.voltou_para_inicio else R.string.voltou_para_lista, app.nome))
    }

    /** Pergunta a pasta. Se ainda não houver nenhuma, vai direto criar uma. */
    private fun escolherPasta(app: App) {
        val pastas = arrumacao.porNome
        if (pastas.isEmpty()) {
            abrirFormulario(null, app)
            return
        }
        val destinos = pastas.map { pasta -> Destino(iconeDaPasta(pasta), pasta.nome) { porNaPasta(app, pasta) } }
        val nova = Destino(R.drawable.ic_mais, getString(R.string.nova_pasta)) { abrirFormulario(null, app) }
        opcoes.perguntar(getString(R.string.qual_pasta, app.nome), destinos + nova)
    }

    private fun porNaPasta(app: App, pasta: Pasta) {
        val nova = arrumacaoAtual().porNaPasta(app.chave, pasta.codigo)
        if (nova == null) mostrarRecado(getString(R.string.pasta_cheia, pasta.nome, Pasta.MAXIMO))
        else mudar(nova, getString(R.string.foi_para_pasta, app.nome, pasta.nome))
    }

    /** Só a loja pode atualizar um aplicativo, então abre a página dele lá. */
    private fun atualizar(app: App) {
        val pagina = Uri.parse("market://details?id=" + app.componente.packageName)
        abrirNoSistema(Intent(Intent.ACTION_VIEW, pagina), R.string.sem_loja)
    }

    /** O próprio Android pergunta se deve mesmo excluir. */
    private fun excluir(app: App) {
        val pacote = Uri.fromParts("package", app.componente.packageName, null)
        val pedido = Intent(Intent.ACTION_DELETE, pacote).putExtra(Intent.EXTRA_USER, app.usuario)
        abrirNoSistema(pedido, R.string.nao_excluiu)
    }

    private fun abrirNoSistema(pedido: Intent, seFalhar: Int) {
        try {
            startActivity(pedido.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, seFalhar, Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, seFalhar, Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- Troca de ícone ----------

    private fun prepararTroca() {
        previa = findViewById<ImageView>(R.id.previa)
        findViewById<TextView>(R.id.usar).typeface = letraMedia
        findViewById<TextView>(R.id.trocar_titulo).typeface = letraMedia
        findViewById<View>(R.id.trocar_voltar).setOnClickListener { voltar() }
        findViewById<View>(R.id.automatico).setOnClickListener { escolherDesenho(null) }
        findViewById<View>(R.id.usar).setOnClickListener {
            appEmTroca?.let { preferencias.salvarDesenho(it.chave, desenhoEscolhido) }
            aoEscolherParaPasta?.invoke(desenhoEscolhido)
            montarInicio()
            listaDeApps.notifyDataSetChanged()
            listaDeAchados.notifyDataSetChanged()
            voltar()
        }
        val grade = findViewById<GridView>(R.id.desenhos)
        grade.adapter = gradeDeDesenhos
        grade.setOnItemClickListener { _, _, posicao, _ -> escolherDesenho(Desenho.values()[posicao]) }
        val daPasta = findViewById<GridView>(R.id.desenhos_da_pasta)
        daPasta.adapter = gradeDaPasta
        daPasta.setOnItemClickListener { _, _, posicao, _ -> escolherDesenho(gradeDaPasta.getItem(posicao)) }
    }

    private fun trocarIcone(app: App) {
        appEmTroca = app
        aoEscolherParaPasta = null
        abrirTroca(app.nome, preferencias.desenho(app.chave))
        // A prévia é quase três vezes maior que os ícones das listas, então tem a sua imagem.
        if (app.desenhoAutomatico == null) catalogo.ampliar(app) { imagem ->
            if (appEmTroca === app) {
                logotipoGrande = imagem
                escolherDesenho(desenhoEscolhido)
            }
        }
    }

    private fun trocarIcone(pasta: Pasta) =
        escolherIconeDaPasta(pasta.nome, preferencias.desenho(pasta.codigo)) { preferencias.salvarDesenho(pasta.codigo, it) }

    private fun escolherIconeDoFormulario() {
        val nome = formulario.nome.trim().ifEmpty { getString(R.string.nova_pasta) }
        escolherIconeDaPasta(nome, formulario.desenho, noFormulario = true) { formulario.desenho = it }
    }

    private fun escolherIconeDaPasta(nome: String, atual: Desenho?, noFormulario: Boolean = false, aoUsar: (Desenho?) -> Unit) {
        appEmTroca = null
        aoEscolherParaPasta = aoUsar
        abrirTroca(nome, atual, noFormulario)
    }

    /** A mesma tela para os dois. A pasta mostra o contorno dela em volta do desenho. */
    private fun abrirTroca(nome: String, atual: Desenho?, noFormulario: Boolean = false) {
        trocaNaPasta = noFormulario
        logotipoGrande = null
        val pasta = appEmTroca == null
        findViewById<TextView>(R.id.trocar_titulo).setText(if (pasta) R.string.icone_da_pasta else R.string.trocar)
        findViewById<TextView>(R.id.previa_nome).text = nome
        for (id in SO_DO_APLICATIVO) findViewById<View>(id).visibility = if (pasta) View.GONE else View.VISIBLE
        for (id in SO_DA_PASTA) findViewById<View>(id).visibility = if (pasta) View.VISIBLE else View.GONE
        escolherDesenho(atual)
        mostrar(Tela.TROCAR)
    }

    private fun escolherDesenho(desenho: Desenho?) {
        desenhoEscolhido = desenho
        appEmTroca?.let { desenharIcone(previa, it, desenho, logotipoGrande) }
        val dentro = findViewById<ImageView>(R.id.previa_dentro)
        if (desenho != null) dentro.setImageResource(desenho.recurso) else dentro.setImageDrawable(null)
        gradeDeDesenhos.notifyDataSetChanged()
        gradeDaPasta.notifyDataSetChanged()
    }

    /** O primeiro é a pasta sem nenhum desenho dentro. */
    private inner class GradeDaPasta : BaseAdapter() {
        override fun getCount(): Int = Desenho.values().size + 1
        override fun getItem(posicao: Int): Desenho? = Desenho.values().getOrNull(posicao - 1)
        override fun getItemId(posicao: Int): Long = posicao.toLong()
        override fun getView(posicao: Int, reaproveitada: View?, pai: ViewGroup?): View {
            val celula = reaproveitada ?: layoutInflater.inflate(R.layout.item_desenho_pasta, pai, false)
            val desenho = getItem(posicao)
            val marcado = desenho == desenhoEscolhido
            val icone = celula.findViewById<ImageView>(R.id.icone)
            icone.setImageResource(desenho?.recurso ?: R.drawable.ic_pasta)
            icone.contentDescription = desenho?.nome ?: getString(R.string.so_a_pasta)
            icone.isSelected = marcado
            celula.background = if (marcado) getDrawable(R.drawable.celula) else null
            return celula
        }
    }

    private inner class GradeDeDesenhos : BaseAdapter() {
        override fun getCount(): Int = Desenho.values().size
        override fun getItem(posicao: Int): Any = Desenho.values()[posicao]
        override fun getItemId(posicao: Int): Long = posicao.toLong()
        override fun getView(posicao: Int, reaproveitada: View?, pai: ViewGroup?): View {
            val celula = reaproveitada ?: layoutInflater.inflate(R.layout.item_desenho, pai, false)
            val desenho = Desenho.values()[posicao]
            val marcado = desenho == desenhoEscolhido
            val icone = celula.findViewById<ImageView>(R.id.icone)
            icone.setImageResource(desenho.recurso)
            icone.alpha = if (marcado) 1f else 0.6f
            celula.findViewById<View>(R.id.marca).visibility = if (marcado) View.VISIBLE else View.INVISIBLE
            icone.contentDescription = desenho.nome
            icone.isSelected = marcado
            return celula
        }
    }

    // ---------- Partes comuns ----------

    private val tela: Tela
        get() = sobreposta ?: if (transicao.aberta) Tela.BUSCA else Tela.INICIO

    private fun mostrar(nova: Tela, comMovimento: Boolean = true) {
        // Trocar ícone, escolher a cidade e editar a pasta aparecem e somem de uma vez.
        val antes = sobreposta
        val deUmaVez = antes != null || !comMovimento
        if (antes != null && nova != antes) esconderTeclado()
        if (antes == Tela.CIDADE && nova != Tela.CIDADE) sairDaCidade()
        if (antes == Tela.WIDGETS && nova != Tela.WIDGETS) escolhaDeWidget.fechar()
        sobreposta = nova.takeIf { it != Tela.INICIO && it != Tela.BUSCA }
        findViewById<View>(R.id.trocar).visibility = if (sobreposta == Tela.TROCAR) View.VISIBLE else View.GONE
        findViewById<View>(R.id.cidade).visibility = if (sobreposta == Tela.CIDADE) View.VISIBLE else View.GONE
        findViewById<View>(R.id.pasta).visibility = if (sobreposta == Tela.PASTA) View.VISIBLE else View.GONE
        findViewById<View>(R.id.escolha_de_widget).visibility = if (sobreposta == Tela.WIDGETS) View.VISIBLE else View.GONE
        if (sobreposta != null) {
            esconderTeclado()
            transicao.esconder()
        } else {
            transicao.irPara(aberta = nova == Tela.BUSCA, comMovimento = !deUmaVez)
        }
        if (sobreposta == Tela.CIDADE && antes != Tela.CIDADE) entrarNaCidade()
        if (sobreposta == Tela.WIDGETS && antes != Tela.WIDGETS) escolhaDeWidget.abrir()
    }

    /** Volta para a tela de onde a troca de ícone ou a pasta foi aberta. */
    private fun voltar() = mostrar(when {
        sobreposta == Tela.TROCAR && trocaNaPasta -> Tela.PASTA
        transicao.aberta -> Tela.BUSCA
        else -> Tela.INICIO
    })

    private fun abrir(app: App, vista: View) {
        val lugar = IntArray(2)
        vista.getLocationOnScreen(lugar)
        val area = Rect(lugar[0], lugar[1], lugar[0] + vista.width, lugar[1] + vista.height)
        // A janela cresce a partir do ícone. Quem faz esse movimento é o próprio Android.
        val icone = vista.findViewById<View>(R.id.icone) ?: vista
        val opcoes = ActivityOptions.makeClipRevealAnimation(icone, 0, 0, icone.width, icone.height)
        if (!catalogo.abrir(app, area, opcoes.toBundle())) {
            Toast.makeText(this, R.string.nao_abriu, Toast.LENGTH_SHORT).show()
        }
    }

    private fun preencherLinha(linha: View, app: App, logotipo: Bitmap?) {
        escreverNome(linha, app.nome, letra)
        desenharIcone(linha.findViewById<ImageView>(R.id.icone), app, preferencias.desenho(app.chave), logotipo)
    }

    /**
     * Desenho escolhido, desenho automático ou, na falta deles, o ícone convertido. O
     * [logotipo] tem de vir na medida exata da vista: esticado, ele ficaria borrado.
     */
    private fun desenharIcone(vista: ImageView, app: App, escolhido: Desenho?, logotipo: Bitmap?) {
        val desenho = escolhido ?: app.desenhoAutomatico
        when {
            desenho != null -> vista.setImageResource(desenho.recurso)
            logotipo != null -> vista.setImageBitmap(logotipo)
            else -> vista.setImageDrawable(null)
        }
    }

    private fun carregarLetra(peso: Int): Typeface =
        Typeface.Builder(assets, "manrope.ttf").setFontVariationSettings("'wght' $peso").build()
            ?: Typeface.SANS_SERIF

    private fun inflar(layout: Int, pai: ViewGroup?): View =
        layoutInflater.inflate(layout, pai, false).also { aplicarLetra(it) }

    private fun aplicarLetra(vista: View) {
        if (vista is TextView) vista.typeface = letra
        if (vista is ViewGroup) for (i in 0 until vista.childCount) aplicarLetra(vista.getChildAt(i))
    }

    /** Deixa espaço para a barra de cima, a de baixo e o teclado. */
    @Suppress("DEPRECATION")
    private fun ajustarBordas() {
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        val raiz = findViewById<View>(R.id.raiz)
        if (Build.VERSION.SDK_INT >= 30) raiz.setWindowInsetsAnimationCallback(Teclado(raiz) { baseDaBusca() })
        raiz.setOnApplyWindowInsetsListener { vista, bordas ->
            if (Build.VERSION.SDK_INT >= 30) {
                val tipos = WindowInsets.Type.systemBars() or
                    WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()
                val b = bordas.getInsets(tipos)
                vista.setPadding(b.left, b.top, b.right, b.bottom)
                val gestos = bordas.getInsets(WindowInsets.Type.mandatorySystemGestures())
                transicao.reservar(gestos.top, gestos.bottom)
                tecladoAberto = bordas.getInsets(WindowInsets.Type.ime()).bottom > 0
            } else {
                vista.setPadding(
                    bordas.systemWindowInsetLeft, bordas.systemWindowInsetTop,
                    bordas.systemWindowInsetRight, bordas.systemWindowInsetBottom
                )
                if (Build.VERSION.SDK_INT == 29) {
                    val gestos = bordas.mandatorySystemGestureInsets
                    transicao.reservar(gestos.top, gestos.bottom)
                }
                // Antes do Android 11 não há outro jeito de saber: nenhuma barra é tão alta.
                tecladoAberto = bordas.systemWindowInsetBottom > dp(120)
            }
            atualizarCampo()
            bordas
        }
    }

    /** O que sobe e desce junto com o teclado. A lista completa fica parada no lugar. */
    private fun baseDaBusca(): List<View> = BASE_DA_BUSCA.map { findViewById<View>(it) }

    // ---------- Tela inicial padrão ----------

    private fun ehPadrao(): Boolean {
        val intencao = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return packageManager.resolveActivity(intencao, 0)?.activityInfo?.packageName == packageName
    }

    @Suppress("DEPRECATION")
    private fun pedirParaSerPadrao() {
        if (Build.VERSION.SDK_INT >= 29) {
            val papeis = getSystemService(RoleManager::class.java)
            if (papeis.isRoleAvailable(RoleManager.ROLE_HOME) && !papeis.isRoleHeld(RoleManager.ROLE_HOME)) {
                startActivityForResult(papeis.createRequestRoleIntent(RoleManager.ROLE_HOME), 1)
                return
            }
        }
        startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
    }

    private companion object {
        /** Os que ficam abaixo da lista do início, com 48 dp cada um. */
        val AVISOS = intArrayOf(R.id.definir_padrao, R.id.aviso_fundo, R.id.dica)

        val BASE_DA_BUSCA = intArrayOf(R.id.area_do_campo, R.id.achados, R.id.vazio, R.id.recado_busca, R.id.itens_da_aberta)

        val SO_DO_APLICATIVO = intArrayOf(R.id.previa, R.id.trocar_escolha, R.id.desenhos, R.id.automatico)
        val SO_DA_PASTA = intArrayOf(R.id.previa_da_pasta, R.id.desenhos_da_pasta)

        /** A linha "Adicionar aplicativos". Nenhum aplicativo tem uma chave assim. */
        const val ADICIONAR = "adicionar"

        val FAVORITOS_INICIAIS =
            listOf(Desenho.TELEFONE, Desenho.MENSAGEM, Desenho.AGENDA, Desenho.CAMERA, Desenho.MUSICA)
    }
}
