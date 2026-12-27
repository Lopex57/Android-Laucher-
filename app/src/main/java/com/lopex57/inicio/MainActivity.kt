package com.lopex57.inicio

import android.app.Activity
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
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

/** A tela inicial. As três telas ficam aqui e trocam na hora, sem animação. */
class MainActivity : Activity() {
    private enum class Tela { INICIO, BUSCA, TROCAR }

    private lateinit var preferencias: Preferencias
    private lateinit var catalogo: Catalogo
    private lateinit var letraFina: Typeface
    private lateinit var letra: Typeface
    private lateinit var letraMedia: Typeface

    private lateinit var campo: EditText
    private lateinit var hora: TextView
    private lateinit var data: TextView
    private lateinit var areaDosFavoritos: LinearLayout
    private lateinit var previa: ImageView

    private var tela = Tela.INICIO
    private var origemDaTroca = Tela.BUSCA
    private var todos: List<App> = emptyList()
    private var filtrados: List<App> = emptyList()
    private var appEmTroca: App? = null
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
        letraFina = carregarLetra(300)
        letra = carregarLetra(400)
        letraMedia = carregarLetra(500)

        setContentView(R.layout.tela)
        aplicarLetra(findViewById<View>(R.id.raiz))
        ajustarBordas()
        prepararInicio()
        prepararBusca()
        prepararTroca()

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
        findViewById<View>(R.id.definir_padrao).visibility = if (ehPadrao()) View.GONE else View.VISIBLE
    }

    override fun onStop() {
        unregisterReceiver(relogio)
        mostrar(Tela.INICIO)
        super.onStop()
    }

    override fun onDestroy() {
        catalogo.encerrar()
        super.onDestroy()
    }

    /** Chamado quando o botão ou gesto de início é usado com o launcher já aberto. */
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        mostrar(Tela.INICIO)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        when (tela) {
            Tela.TROCAR -> mostrar(origemDaTroca)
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
        findViewById<View>(R.id.abrir_busca).setOnClickListener { mostrar(Tela.BUSCA) }
        findViewById<View>(R.id.definir_padrao).setOnClickListener { pedirParaSerPadrao() }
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
            linha.setOnLongClickListener { trocarIcone(app); true }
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
        val lista = findViewById<ListView>(R.id.lista)
        lista.adapter = listaDeApps
        lista.setOnItemClickListener { _, linha, posicao, _ -> abrir(filtrados[posicao], linha) }
        lista.setOnItemLongClickListener { _, _, posicao, _ -> trocarIcone(filtrados[posicao]); true }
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

    // ---------- Troca de ícone ----------

    private fun prepararTroca() {
        previa = findViewById<ImageView>(R.id.previa)
        findViewById<TextView>(R.id.usar).typeface = letraMedia
        findViewById<TextView>(R.id.trocar_titulo).typeface = letraMedia
        findViewById<View>(R.id.trocar_voltar).setOnClickListener { mostrar(origemDaTroca) }
        findViewById<View>(R.id.automatico).setOnClickListener { escolherDesenho(null) }
        findViewById<View>(R.id.fixar).setOnClickListener { alternarFavorito() }
        findViewById<View>(R.id.usar).setOnClickListener {
            appEmTroca?.let { preferencias.salvarDesenho(it, desenhoEscolhido) }
            mostrarFavoritos()
            listaDeApps.notifyDataSetChanged()
            mostrar(origemDaTroca)
        }
        val grade = findViewById<GridView>(R.id.desenhos)
        grade.adapter = gradeDeDesenhos
        grade.setOnItemClickListener { _, _, posicao, _ -> escolherDesenho(Desenho.values()[posicao]) }
    }

    private fun trocarIcone(app: App) {
        origemDaTroca = tela
        appEmTroca = app
        findViewById<TextView>(R.id.previa_nome).text = app.nome
        atualizarBotaoFixar(app)
        escolherDesenho(preferencias.desenho(app))
        mostrar(Tela.TROCAR)
    }

    private fun escolherDesenho(desenho: Desenho?) {
        desenhoEscolhido = desenho
        appEmTroca?.let { desenharIcone(previa, it, desenho) }
        gradeDeDesenhos.notifyDataSetChanged()
    }

    private fun alternarFavorito() {
        val app = appEmTroca ?: return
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
        atualizarBotaoFixar(app)
        mostrarFavoritos()
    }

    private fun atualizarBotaoFixar(app: App) {
        val fixado = app.chave in preferencias.favoritos.orEmpty()
        findViewById<TextView>(R.id.fixar).setText(if (fixado) R.string.desafixar else R.string.fixar)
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
            icone.setColorFilter(getColor(if (marcado) R.color.fundo else R.color.texto))
            icone.setBackgroundResource(if (marcado) R.drawable.circulo_marcado else R.drawable.circulo)
            icone.contentDescription = desenho.nome
            icone.isSelected = marcado
            return celula
        }
    }

    // ---------- Partes comuns ----------

    private fun mostrar(nova: Tela) {
        if (nova == tela) return
        val saindoDaBusca = tela == Tela.BUSCA
        tela = nova
        findViewById<View>(R.id.inicio).visibility = if (nova == Tela.INICIO) View.VISIBLE else View.GONE
        findViewById<View>(R.id.busca).visibility = if (nova == Tela.BUSCA) View.VISIBLE else View.GONE
        findViewById<View>(R.id.trocar).visibility = if (nova == Tela.TROCAR) View.VISIBLE else View.GONE

        val teclado = getSystemService(InputMethodManager::class.java)
        if (saindoDaBusca) teclado.hideSoftInputFromWindow(campo.windowToken, 0)
        if (nova == Tela.INICIO) {
            campo.setText("")
            findViewById<ListView>(R.id.lista).setSelection(0)
        }
        if (nova == Tela.BUSCA) {
            campo.requestFocus()
            campo.post { teclado.showSoftInput(campo, 0) }
        }
    }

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
        val margem = if (desenho != null) (vista.layoutParams.width * 0.27f).toInt() else 0
        vista.setPadding(margem, margem, margem, margem)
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
            } else {
                vista.setPadding(
                    bordas.systemWindowInsetLeft, bordas.systemWindowInsetTop,
                    bordas.systemWindowInsetRight, bordas.systemWindowInsetBottom
                )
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
