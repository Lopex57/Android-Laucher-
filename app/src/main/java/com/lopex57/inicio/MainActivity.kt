package com.lopex57.inicio

import android.app.Activity
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.util.Date
import java.util.Locale

/** A tela inicial. As três telas ficam aqui; a [Transicao] move as duas primeiras. */
class MainActivity : Activity() {
    private enum class Tela { INICIO, BUSCA, TROCAR }

    private lateinit var preferencias: Preferencias
    private lateinit var catalogo: Catalogo
    private lateinit var fundoPreto: FundoPreto
    private lateinit var transicao: Transicao
    private lateinit var recentes: Recentes
    private lateinit var letraFina: Typeface
    private lateinit var letra: Typeface
    private lateinit var letraMedia: Typeface

    private lateinit var campo: EditText
    private lateinit var hora: TextView
    private lateinit var data: TextView
    private lateinit var areaDosFavoritos: LinearLayout
    private lateinit var previa: ImageView
    private lateinit var lista: ListView
    private lateinit var opcoes: View

    private var trocandoIcone = false
    private var todos: List<App> = emptyList()
    private var filtrados: List<App> = emptyList()
    private var appEmTroca: App? = null
    private var appDasOpcoes: App? = null
    private var desenhoEscolhido: Desenho? = null

    private val listaDeApps = ListaDeApps()
    private val gradeDeDesenhos = GradeDeDesenhos()

    /** O Android avisa a cada minuto, e só enquanto a tela inicial está visível. */
    private val relogio = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = atualizarRelogio()
    }

    // ---------- Ciclo de vida ----------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferencias = Preferencias(this)
        fundoPreto = FundoPreto(this)
        recentes = Recentes(this) { abrirNoSistema(it, R.string.nao_abriu) }
        letraFina = carregarLetra(300)
        letra = carregarLetra(400)
        letraMedia = carregarLetra(500)

        setContentView(R.layout.tela)
        aplicarLetra(findViewById<View>(R.id.raiz))
        ajustarBordas()
        prepararInicio()
        prepararBusca()
        prepararTransicao()
        prepararTroca()
        prepararOpcoes()

        catalogo = Catalogo(applicationContext) { apps -> receberApps(apps) }
        catalogo.iniciar()
    }

    override fun onStart() {
        super.onStart()
        val filtro = IntentFilter(Intent.ACTION_TIME_TICK)
        filtro.addAction(Intent.ACTION_TIME_CHANGED)
        filtro.addAction(Intent.ACTION_TIMEZONE_CHANGED)
        registerReceiver(relogio, filtro)
        atualizarRelogio()
    }

    override fun onResume() {
        super.onResume()
        atualizarAvisos()
    }

    override fun onStop() {
        unregisterReceiver(relogio)
        fecharOpcoes()
        mostrar(Tela.INICIO, comMovimento = false)
        super.onStop()
    }

    override fun onDestroy() {
        catalogo.encerrar()
        super.onDestroy()
    }

    /** Chamado quando o botão ou gesto de início é usado com o launcher já aberto. */
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        fecharOpcoes()
        mostrar(Tela.INICIO)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (fecharOpcoes()) return
        when (tela) {
            Tela.TROCAR -> voltarDaTroca()
            Tela.BUSCA -> mostrar(Tela.INICIO)
            // No início não há para onde voltar.
            Tela.INICIO -> if (!ehPadrao()) super.onBackPressed()
        }
    }

    // ---------- Início ----------

    private fun prepararInicio() {
        hora = findViewById<TextView>(R.id.hora)
        data = findViewById<TextView>(R.id.data)
        areaDosFavoritos = findViewById<LinearLayout>(R.id.favoritos)
        hora.typeface = letraFina
        hora.fontFeatureSettings = "tnum"
        hora.setOnLongClickListener {
            transicao.desistir()
            recentes.explicar()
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
        val padrao = ehPadrao()
        val oferecerFundo = padrao && !preferencias.dispensouFundoPreto && fundoPreto.podeOferecer()
        findViewById<View>(R.id.definir_padrao).visibility = if (padrao) View.GONE else View.VISIBLE
        findViewById<View>(R.id.aviso_fundo).visibility = if (oferecerFundo) View.VISIBLE else View.GONE

        // Some depois do primeiro uso, mas fica para quem usa o leitor de tela,
        // porque nesse caso o gesto não chega ao launcher.
        val leitorDeTela = getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled
        val mostrarDica = leitorDeTela || !preferencias.conheceOGesto
        findViewById<View>(R.id.dica).visibility = if (mostrarDica) View.VISIBLE else View.GONE
    }

    private fun atualizarRelogio() {
        val agora = Date()
        val formatoDaHora = if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm"
        hora.text = DateFormat.format(formatoDaHora, agora)
        val idioma = Locale.getDefault()
        val formatoDaData = DateFormat.getBestDateTimePattern(idioma, "EEEEdMMMM")
        data.text = DateFormat.format(formatoDaData, agora).toString()
            .replaceFirstChar { it.titlecase(idioma) }
    }

    private fun receberApps(apps: List<App>) {
        todos = apps
        if (preferencias.favoritos == null && apps.isNotEmpty()) {
            preferencias.favoritos = FAVORITOS_INICIAIS.mapNotNull { desenho ->
                apps.firstOrNull { it.desenhoAutomatico == desenho }?.chave
            }
        }
        mostrarFavoritos()
        filtrar()
    }

    private fun mostrarFavoritos() {
        areaDosFavoritos.removeAllViews()
        val porChave = todos.associateBy { it.chave }
        for (app in preferencias.favoritos.orEmpty().mapNotNull { porChave[it] }) {
            val linha = layoutInflater.inflate(R.layout.item_favorito, areaDosFavoritos, false)
            aplicarLetra(linha)
            preencherLinha(linha, app)
            linha.setOnClickListener { abrir(app, it) }
            linha.setOnLongClickListener { abrirOpcoes(app, it); true }
            areaDosFavoritos.addView(linha)
        }
    }

    // ---------- Busca ----------

    private fun prepararBusca() {
        campo = findViewById<EditText>(R.id.campo)
        findViewById<View>(R.id.busca_voltar).setOnClickListener { mostrar(Tela.INICIO) }
        campo.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = filtrar()
        })
        // A tecla de confirmar do teclado abre o primeiro resultado.
        campo.setOnEditorActionListener { vista, _, _ ->
            if (campo.text.isNotBlank()) filtrados.firstOrNull()?.let { abrir(it, vista) }
            true
        }
        lista = findViewById<ListView>(R.id.lista)
        lista.adapter = listaDeApps
        lista.setOnItemClickListener { _, linha, posicao, _ -> abrir(filtrados[posicao], linha) }
        lista.setOnItemLongClickListener { _, linha, posicao, _ -> abrirOpcoes(filtrados[posicao], linha); true }
    }

    private fun filtrar() {
        val texto = simplificar(campo.text.toString())
        filtrados = if (texto.isEmpty()) todos else todos
            .map { it to notaDaBusca(it.nomeDeBusca, texto) }
            .filter { it.second >= 0 }
            .sortedBy { it.second }
            .map { it.first }
        listaDeApps.notifyDataSetChanged()
        findViewById<View>(R.id.vazio).visibility =
            if (filtrados.isEmpty() && texto.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private inner class ListaDeApps : BaseAdapter() {
        override fun getCount(): Int = filtrados.size
        override fun getItem(posicao: Int): Any = filtrados[posicao]
        override fun getItemId(posicao: Int): Long = posicao.toLong()
        override fun getView(posicao: Int, reaproveitada: View?, pai: ViewGroup?): View {
            val linha = reaproveitada
                ?: layoutInflater.inflate(R.layout.item_app, pai, false).also { aplicarLetra(it) }
            preencherLinha(linha, filtrados[posicao])
            return linha
        }
    }

    // ---------- Arrastar ----------

    private fun prepararTransicao() {
        transicao = Transicao(
            inicio = findViewById<View>(R.id.inicio),
            busca = findViewById<View>(R.id.busca),
            lista = lista,
            cancelarToque = { cancelarToque(it) },
            aoComecar = { esconderTeclado() },
            aoParar = { aberta, comDedo -> aoPararTransicao(aberta, comDedo) }
        )
    }

    /**
     * No início, arrastar para cima abre os aplicativos. Na lista, puxar para
     * baixo a partir do topo volta. Os outros toques seguem o caminho normal.
     */
    override fun dispatchTouchEvent(toque: MotionEvent): Boolean {
        val livre = !trocandoIcone && opcoes.visibility != View.VISIBLE
        return transicao.tratar(toque, livre) || super.dispatchTouchEvent(toque)
    }

    /** Avisa ao item tocado que virou arrasto, para ele não abrir nem mostrar opções. */
    private fun cancelarToque(toque: MotionEvent) {
        val cancelamento = MotionEvent.obtain(toque)
        cancelamento.action = MotionEvent.ACTION_CANCEL
        super.dispatchTouchEvent(cancelamento)
        cancelamento.recycle()
    }

    /** O que dá trabalho fica para depois do movimento, com a tela já escondida. */
    private fun aoPararTransicao(aberta: Boolean, comDedo: Boolean) {
        if (!aberta) {
            if (campo.text.isNotEmpty()) campo.setText("")
            if (lista.canScrollList(-1)) lista.setSelection(0)
            return
        }
        // O teclado só abre ao tocar no campo, para a lista aparecer inteira.
        findViewById<View>(R.id.busca).requestFocus()
        if (comDedo && !preferencias.conheceOGesto) {
            preferencias.conheceOGesto = true
            atualizarAvisos()
        }
    }

    private fun esconderTeclado() {
        if (!campo.hasFocus()) return
        val teclado = getSystemService(InputMethodManager::class.java)
        teclado.hideSoftInputFromWindow(campo.windowToken, 0)
    }

    // ---------- Opções do aplicativo ----------

    private fun prepararOpcoes() {
        opcoes = findViewById<View>(R.id.opcoes)
        opcoes.setOnClickListener { fecharOpcoes() }
        aoEscolher(R.id.opcao_fixar) { alternarFavorito(it) }
        aoEscolher(R.id.opcao_icone) { trocarIcone(it) }
        aoEscolher(R.id.opcao_atualizar) { atualizar(it) }
        aoEscolher(R.id.opcao_excluir) { excluir(it) }
    }

    private fun aoEscolher(botao: Int, acao: (App) -> Unit) {
        findViewById<View>(botao).setOnClickListener {
            val app = appDasOpcoes
            fecharOpcoes()
            if (app != null) acao(app)
        }
    }

    /** Mostra a barrinha logo acima do aplicativo ou, sem espaço, logo abaixo. */
    private fun abrirOpcoes(app: App, linha: View) {
        appDasOpcoes = app
        transicao.desistir()
        val fixado = app.chave in preferencias.favoritos.orEmpty()
        findViewById<TextView>(R.id.opcao_fixar).setText(if (fixado) R.string.desafixar else R.string.fixar)
        findViewById<View>(R.id.opcao_excluir).visibility = if (app.podeExcluir) View.VISIBLE else View.GONE

        val raiz = findViewById<View>(R.id.raiz)
        val posicaoDaLinha = IntArray(2)
        val posicaoDaRaiz = IntArray(2)
        linha.getLocationInWindow(posicaoDaLinha)
        raiz.getLocationInWindow(posicaoDaRaiz)
        val barra = findViewById<View>(R.id.barra)
        val altura = barra.layoutParams.height
        val topoDaLinha = posicaoDaLinha[1] - posicaoDaRaiz[1] - raiz.paddingTop
        val acima = topoDaLinha - altura
        barra.translationY = (if (acima >= 0) acima else topoDaLinha + linha.height).toFloat()
        opcoes.visibility = View.VISIBLE
    }

    /** Devolve verdadeiro se a barrinha estava aberta. */
    private fun fecharOpcoes(): Boolean {
        if (opcoes.visibility != View.VISIBLE) return false
        opcoes.visibility = View.GONE
        appDasOpcoes = null
        return true
    }

    private fun alternarFavorito(app: App) {
        // Descarta os que já foram desinstalados, para não ocuparem lugar.
        val instalados = todos.map { it.chave }.toSet()
        val atuais = preferencias.favoritos.orEmpty().filter { it in instalados }
        preferencias.favoritos = when {
            app.chave in atuais -> atuais - app.chave
            atuais.size < Preferencias.MAXIMO_DE_FAVORITOS -> atuais + app.chave
            else -> {
                Toast.makeText(this, R.string.cheio, Toast.LENGTH_SHORT).show()
                return
            }
        }
        mostrarFavoritos()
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
        findViewById<View>(R.id.trocar_voltar).setOnClickListener { voltarDaTroca() }
        findViewById<View>(R.id.automatico).setOnClickListener { escolherDesenho(null) }
        findViewById<View>(R.id.usar).setOnClickListener {
            appEmTroca?.let { preferencias.salvarDesenho(it, desenhoEscolhido) }
            mostrarFavoritos()
            listaDeApps.notifyDataSetChanged()
            voltarDaTroca()
        }
        val grade = findViewById<GridView>(R.id.desenhos)
        grade.adapter = gradeDeDesenhos
        grade.setOnItemClickListener { _, _, posicao, _ -> escolherDesenho(Desenho.values()[posicao]) }
    }

    private fun trocarIcone(app: App) {
        appEmTroca = app
        findViewById<TextView>(R.id.previa_nome).text = app.nome
        escolherDesenho(preferencias.desenho(app))
        mostrar(Tela.TROCAR)
    }

    private fun escolherDesenho(desenho: Desenho?) {
        desenhoEscolhido = desenho
        appEmTroca?.let { desenharIcone(previa, it, desenho) }
        gradeDeDesenhos.notifyDataSetChanged()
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
        get() = when {
            trocandoIcone -> Tela.TROCAR
            transicao.aberta -> Tela.BUSCA
            else -> Tela.INICIO
        }

    private fun mostrar(nova: Tela, comMovimento: Boolean = true) {
        // A tela de trocar ícone aparece e some de uma vez.
        val deUmaVez = trocandoIcone || !comMovimento
        trocandoIcone = nova == Tela.TROCAR
        findViewById<View>(R.id.trocar).visibility = if (trocandoIcone) View.VISIBLE else View.GONE
        if (trocandoIcone) {
            esconderTeclado()
            transicao.esconder()
        } else {
            transicao.irPara(aberta = nova == Tela.BUSCA, comMovimento = !deUmaVez)
        }
    }

    /** Volta para a tela de onde a troca de ícone foi aberta. */
    private fun voltarDaTroca() = mostrar(if (transicao.aberta) Tela.BUSCA else Tela.INICIO)

    private fun abrir(app: App, vista: View) {
        val lugar = IntArray(2)
        vista.getLocationOnScreen(lugar)
        val area = Rect(lugar[0], lugar[1], lugar[0] + vista.width, lugar[1] + vista.height)
        if (!catalogo.abrir(app, area)) {
            Toast.makeText(this, R.string.nao_abriu, Toast.LENGTH_SHORT).show()
        }
    }

    private fun preencherLinha(linha: View, app: App) {
        linha.findViewById<TextView>(R.id.nome).text = app.nome
        desenharIcone(linha.findViewById<ImageView>(R.id.icone), app, preferencias.desenho(app))
    }

    /** Desenho escolhido, desenho automático ou, na falta deles, o ícone convertido. */
    private fun desenharIcone(vista: ImageView, app: App, escolhido: Desenho?) {
        val desenho = escolhido ?: app.desenhoAutomatico
        when {
            desenho != null -> vista.setImageResource(desenho.recurso)
            app.imagem != null -> vista.setImageBitmap(app.imagem)
            else -> vista.setImageDrawable(null)
        }
    }

    private fun carregarLetra(peso: Int): Typeface =
        Typeface.Builder(assets, "manrope.ttf").setFontVariationSettings("'wght' $peso").build()
            ?: Typeface.SANS_SERIF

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
        findViewById<View>(R.id.raiz).setOnApplyWindowInsetsListener { vista, bordas ->
            if (Build.VERSION.SDK_INT >= 30) {
                val tipos = WindowInsets.Type.systemBars() or
                    WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()
                val b = bordas.getInsets(tipos)
                vista.setPadding(b.left, b.top, b.right, b.bottom)
                val gestos = bordas.getInsets(WindowInsets.Type.mandatorySystemGestures())
                transicao.reservar(gestos.top, gestos.bottom)
            } else {
                vista.setPadding(
                    bordas.systemWindowInsetLeft, bordas.systemWindowInsetTop,
                    bordas.systemWindowInsetRight, bordas.systemWindowInsetBottom
                )
                if (Build.VERSION.SDK_INT == 29) {
                    val gestos = bordas.mandatorySystemGestureInsets
                    transicao.reservar(gestos.top, gestos.bottom)
                }
            }
            bordas
        }
    }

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
        val FAVORITOS_INICIAIS =
            listOf(Desenho.TELEFONE, Desenho.MENSAGEM, Desenho.AGENDA, Desenho.CAMERA, Desenho.MUSICA)
    }
}
