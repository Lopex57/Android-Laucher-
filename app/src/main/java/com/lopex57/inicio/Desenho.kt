package com.lopex57.inicio

/**
 * Os desenhos que podem substituir o ícone de um aplicativo ou ficar dentro do de uma pasta.
 * Na pasta, o contorno dela continua em volta, com o traço da mesma grossura.
 */
enum class Desenho(val recurso: Int, val naPasta: Int, val nome: String) {
    TELEFONE(R.drawable.desenho_telefone, R.drawable.pasta_telefone, "Telefone"),
    MENSAGEM(R.drawable.desenho_mensagem, R.drawable.pasta_mensagem, "Mensagem"),
    AGENDA(R.drawable.desenho_agenda, R.drawable.pasta_agenda, "Agenda"),
    CAMERA(R.drawable.desenho_camera, R.drawable.pasta_camera, "Câmera"),
    MUSICA(R.drawable.desenho_musica, R.drawable.pasta_musica, "Música"),
    EMAIL(R.drawable.desenho_email, R.drawable.pasta_email, "E-mail"),
    MAPA(R.drawable.desenho_mapa, R.drawable.pasta_mapa, "Mapa"),
    FOTO(R.drawable.desenho_foto, R.drawable.pasta_foto, "Foto"),
    GLOBO(R.drawable.desenho_globo, R.drawable.pasta_globo, "Globo"),
    PESSOA(R.drawable.desenho_pessoa, R.drawable.pasta_pessoa, "Pessoa"),
    RELOGIO(R.drawable.desenho_relogio, R.drawable.pasta_relogio, "Relógio"),
    CALCULADORA(R.drawable.desenho_calculadora, R.drawable.pasta_calculadora, "Calculadora"),
    AJUSTES(R.drawable.desenho_ajustes, R.drawable.pasta_ajustes, "Ajustes"),
    NOTA(R.drawable.desenho_nota, R.drawable.pasta_nota, "Nota"),
    LIVRO(R.drawable.desenho_livro, R.drawable.pasta_livro, "Livro"),
    SACOLA(R.drawable.desenho_sacola, R.drawable.pasta_sacola, "Sacola"),
    BANCO(R.drawable.desenho_banco, R.drawable.pasta_banco, "Banco"),
    CARTEIRA(R.drawable.desenho_carteira, R.drawable.pasta_carteira, "Carteira"),
    MOEDA(R.drawable.desenho_moeda, R.drawable.pasta_moeda, "Moeda"),
    CARTAO(R.drawable.desenho_cartao, R.drawable.pasta_cartao, "Cartão"),
    ESCUDO(R.drawable.desenho_escudo, R.drawable.pasta_escudo, "Escudo"),
    GRAFICO(R.drawable.desenho_grafico, R.drawable.pasta_grafico, "Gráfico"),
    CADEADO(R.drawable.desenho_cadeado, R.drawable.pasta_cadeado, "Cadeado"),
    CHAVE(R.drawable.desenho_chave, R.drawable.pasta_chave, "Chave"),
    CASA(R.drawable.desenho_casa, R.drawable.pasta_casa, "Casa"),
    CORACAO(R.drawable.desenho_coracao, R.drawable.pasta_coracao, "Coração"),
    FONE(R.drawable.desenho_fone, R.drawable.pasta_fone, "Fone"),
    JORNAL(R.drawable.desenho_jornal, R.drawable.pasta_jornal, "Jornal"),
    MALA(R.drawable.desenho_mala, R.drawable.pasta_mala, "Mala"),
    MICROFONE(R.drawable.desenho_microfone, R.drawable.pasta_microfone, "Microfone"),
    ONIBUS(R.drawable.desenho_onibus, R.drawable.pasta_onibus, "Ônibus"),
    TALHER(R.drawable.desenho_talher, R.drawable.pasta_talher, "Talheres"),
    TAREFA(R.drawable.desenho_tarefa, R.drawable.pasta_tarefa, "Tarefas"),
    ARQUIVO(R.drawable.desenho_arquivo, R.drawable.pasta_arquivo, "Arquivo"),
    VIDEO(R.drawable.desenho_video, R.drawable.pasta_video, "Vídeo");

    companion object {
        fun porCodigo(codigo: String?): Desenho? = values().firstOrNull { it.name == codigo }
    }
}
