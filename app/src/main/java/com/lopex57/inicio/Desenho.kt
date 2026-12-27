package com.lopex57.inicio

/** Os desenhos que podem substituir o ícone de um aplicativo. */
enum class Desenho(val recurso: Int, val nome: String) {
    TELEFONE(R.drawable.desenho_telefone, "Telefone"),
    MENSAGEM(R.drawable.desenho_mensagem, "Mensagem"),
    AGENDA(R.drawable.desenho_agenda, "Agenda"),
    CAMERA(R.drawable.desenho_camera, "Câmera"),
    MUSICA(R.drawable.desenho_musica, "Música"),
    EMAIL(R.drawable.desenho_email, "E-mail"),
    MAPA(R.drawable.desenho_mapa, "Mapa"),
    FOTO(R.drawable.desenho_foto, "Foto"),
    GLOBO(R.drawable.desenho_globo, "Globo"),
    PESSOA(R.drawable.desenho_pessoa, "Pessoa"),
    RELOGIO(R.drawable.desenho_relogio, "Relógio"),
    CALCULADORA(R.drawable.desenho_calculadora, "Calculadora"),
    AJUSTES(R.drawable.desenho_ajustes, "Ajustes"),
    NOTA(R.drawable.desenho_nota, "Nota"),
    LIVRO(R.drawable.desenho_livro, "Livro"),
    SACOLA(R.drawable.desenho_sacola, "Sacola"),
    BANCO(R.drawable.desenho_banco, "Banco"),
    CARTEIRA(R.drawable.desenho_carteira, "Carteira"),
    MOEDA(R.drawable.desenho_moeda, "Moeda"),
    CARTAO(R.drawable.desenho_cartao, "Cartão"),
    ESCUDO(R.drawable.desenho_escudo, "Escudo"),
    GRAFICO(R.drawable.desenho_grafico, "Gráfico"),
    CADEADO(R.drawable.desenho_cadeado, "Cadeado"),
    CHAVE(R.drawable.desenho_chave, "Chave");

    companion object {
        fun porCodigo(codigo: String?): Desenho? = values().firstOrNull { it.name == codigo }
    }
}
