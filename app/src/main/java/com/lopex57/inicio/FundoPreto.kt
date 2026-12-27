package com.lopex57.inicio

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlin.concurrent.thread

/**
 * Troca o papel de parede por preto. O launcher já é preto, mas o papel de
 * parede costuma aparecer em outras partes do sistema, como nos recentes.
 */
class FundoPreto(context: Context) {
    private val papelDeParede = WallpaperManager.getInstance(context)
    private val dados = context.getSharedPreferences("inicio", Context.MODE_PRIVATE)
    private val principal = Handler(Looper.getMainLooper())

    fun podeOferecer(): Boolean =
        papelDeParede.isWallpaperSupported && papelDeParede.isSetWallpaperAllowed && !jaEhPreto()

    private fun jaEhPreto(): Boolean {
        val atual = papelDeParede.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
        if (atual > 0 && atual == dados.getInt("fundo_aplicado", -1)) return true
        if (Build.VERSION.SDK_INT < 27) return false
        // Também reconhece um fundo preto que você mesmo tenha escolhido.
        val cores = papelDeParede.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return false
        return cores.primaryColor.toArgb() == Color.BLACK && cores.secondaryColor == null
    }

    /** Muda só o fundo da tela inicial; o da tela de bloqueio não é pedido. */
    fun aplicar(aoTerminar: (Boolean) -> Unit) {
        thread {
            val deuCerto = try {
                // Uma imagem pequena basta: o Android estica, e a cor é uma só.
                val imagem = Bitmap.createBitmap(108, 240, Bitmap.Config.ARGB_8888)
                imagem.eraseColor(Color.BLACK)
                papelDeParede.setBitmap(imagem, null, true, WallpaperManager.FLAG_SYSTEM)
                val novo = papelDeParede.getWallpaperId(WallpaperManager.FLAG_SYSTEM)
                dados.edit().putInt("fundo_aplicado", novo).apply()
                true
            } catch (e: java.io.IOException) {
                false
            } catch (e: RuntimeException) {
                false
            }
            principal.post { aoTerminar(deuCerto) }
        }
    }
}
