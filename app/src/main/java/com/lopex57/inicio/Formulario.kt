package com.lopex57.inicio

import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView

/** A tela de criar ou editar uma pasta: o ícone, o nome e os aplicativos que vão nela. */
class Formulario(
    private val tela: View,
    private val inflar: (Int, ViewGroup?) -> View,
    private val desenharIcone: (ImageView, App) -> Unit,
    private val avisar: (String) -> Unit
) {
    private val titulo = tela.findViewById<TextView>(R.id.pasta_titulo)
    private val campo = tela.findViewById<EditText>(R.id.pasta_nome)
    private val conta = tela.findViewById<TextView>(R.id.pasta_conta)
    private val lista = tela.findViewById<ListView>(R.id.pasta_lista)
    private val icone = tela.findViewById<ImageView>(R.id.pasta_desenho)
    private val botao = tela.findViewById<TextView>(R.id.pasta_salvar)

    private val adaptador = Aplicativos()
    private var arrumacao = Arrumacao(emptyList(), emptyList())
    private var linhas: List<App> = emptyList()
    private var primeiros: List<String> = emptyList()
    private val marcados = LinkedHashSet<String>()

    /** A pasta que está sendo editada, ou nulo se for uma nova. */
    var pasta: Pasta? = null
        private set

    /** O aplicativo que foi segurado para criar a pasta. */
    var origem: String? = null
        private set

    /** O desenho dentro da pasta, ou nulo para ela ficar vazia. */
    var desenho: Desenho? = null
        set(valor) {
            field = valor
            icone.setImageResource(valor?.naPasta ?: R.drawable.ic_pasta)
        }

    val nome: String
        get() = campo.text.toString()

    val escolhidos: List<String>
        get() = marcados.toList()

    init {
        lista.adapter = adaptador
        lista.setOnItemClickListener { _, _, posicao, _ -> alternar(linhas[posicao].chave) }
    }

    fun abrir(pasta: Pasta?, desenho: Desenho?, origem: App?, todos: List<App>, arrumacao: Arrumacao) {
        this.pasta = pasta
        this.desenho = desenho
        this.origem = origem?.chave
        this.arrumacao = arrumacao
        // Os marcados vêm primeiro, e a ordem não muda enquanto a tela está aberta.
        primeiros = pasta?.apps ?: listOfNotNull(origem?.chave)
        marcados.clear()
        marcados.addAll(primeiros)
        titulo.setText(if (pasta == null) R.string.nova_pasta else R.string.editar_pasta)
        botao.setText(if (pasta == null) R.string.criar_pasta else R.string.salvar)
        campo.setText(pasta?.nome.orEmpty())
        campo.setSelection(campo.text.length)
        receber(todos)
        lista.setSelection(0)
    }

    /** Chamado também com a tela aberta, quando algo é instalado ou removido. */
    fun receber(todos: List<App>) {
        val porChave = todos.associateBy { it.chave }
        marcados.retainAll(porChave.keys)
        linhas = primeiros.mapNotNull { porChave[it] } + todos.filter { it.chave !in primeiros }
        atualizar()
    }

    private fun alternar(chave: String) {
        if (chave in marcados) {
            marcados.remove(chave)
        } else {
            if (marcados.size >= Pasta.MAXIMO) {
                avisar(tela.context.getString(R.string.limite_da_pasta, Pasta.MAXIMO))
                return
            }
            marcados.add(chave)
        }
        atualizar()
    }

    private fun atualizar() {
        adaptador.notifyDataSetChanged()
        conta.text = tela.context.getString(R.string.conta_da_pasta, marcados.size, Pasta.MAXIMO)
        botao.isEnabled = marcados.isNotEmpty()
        botao.alpha = if (marcados.isNotEmpty()) 1f else 0.4f
    }

    /** Onde o aplicativo está agora, para ficar claro que ele vai mudar de lugar. */
    private fun ondeEsta(chave: String): String {
        val outra = arrumacao.pastaDe(chave)
        return when {
            chave in marcados -> ""
            outra != null && outra.codigo != pasta?.codigo -> outra.nome
            chave in arrumacao.itens -> tela.context.getString(R.string.no_inicio)
            else -> ""
        }
    }

    private inner class Aplicativos : BaseAdapter() {
        override fun getCount(): Int = linhas.size
        override fun getItem(posicao: Int): Any = linhas[posicao]
        override fun getItemId(posicao: Int): Long = posicao.toLong()
        override fun getView(posicao: Int, reaproveitada: View?, pai: ViewGroup?): View {
            val linha = reaproveitada ?: inflar(R.layout.item_escolha, pai)
            val app = linhas[posicao]
            val marcado = app.chave in marcados
            linha.findViewById<TextView>(R.id.nome).text = app.nome
            linha.findViewById<TextView>(R.id.onde).text = ondeEsta(app.chave)
            linha.findViewById<ImageView>(R.id.marca)
                .setImageResource(if (marcado) R.drawable.marca_sim else R.drawable.marca_nao)
            desenharIcone(linha.findViewById<ImageView>(R.id.icone), app)
            linha.contentDescription =
                tela.context.getString(if (marcado) R.string.marcado else R.string.desmarcado, app.nome)
            return linha
        }
    }
}
