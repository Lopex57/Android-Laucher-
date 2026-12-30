package com.lopex57.inicio

import java.text.Normalizer
import java.util.Locale

/** Tira acentos e maiúsculas: "Câmera" vira "camera". */
fun simplificar(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        .lowercase(Locale.ROOT)
        .trim()

/** 0 = o nome começa com o texto, 1 = alguma palavra começa, 2 = contém, -1 = não tem. */
fun notaDaBusca(nome: String, texto: String): Int = when {
    nome.startsWith(texto) -> 0
    nome.contains(" $texto") -> 1
    nome.contains(texto) -> 2
    else -> -1
}
