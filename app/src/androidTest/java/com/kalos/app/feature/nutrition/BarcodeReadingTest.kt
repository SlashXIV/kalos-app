package com.kalos.app.feature.nutrition

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Lire un code-barres sans rien envoyer : les deux moitiés d'une même promesse. */
@RunWith(AndroidJUnit4::class)
class BarcodeReadingTest {

    /** Dessine un EAN-13 : motifs L, G et R de chaque chiffre, parité donnée par le premier. */
    private fun ean13(code: String): Bitmap {
        val left = listOf("0001101", "0011001", "0010011", "0111101", "0100011", "0110001", "0101111", "0111011", "0110111", "0001011")
        val parity = listOf("LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG", "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL")
        fun invert(s: String) = s.map { if (it == '0') '1' else '0' }.joinToString("")
        val d = code.map { it.digitToInt() }
        val bars = "101" + (1..6).joinToString("") { i -> left[d[i]].let { if (parity[d[0]][i - 1] == 'L') it else invert(it).reversed() } } +
            "01010" + (7..12).joinToString("") { i -> invert(left[d[i]]) } + "101"
        val unit = 5
        return Bitmap.createBitmap((bars.length + 40) * unit, 400, Bitmap.Config.ARGB_8888).also { b ->
            val canvas = Canvas(b).apply { drawColor(Color.WHITE) }
            bars.forEachIndexed { i, c -> if (c == '1') canvas.drawRect((20f + i) * unit, 60f, (21f + i) * unit, 340f, Paint()) }
        }
    }

    @Test
    fun aBarcodeIsReadOnTheDevice() {
        val found = Tasks.await(BarcodeScanning.getClient().process(InputImage.fromBitmap(ean13("3017620422003"), 0)))

        assertEquals(listOf("3017620422003"), found.map { it.rawValue })
    }

    @Test
    fun nothingIsLeftToSendUsageStatistics() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS)
        val components = info.services.orEmpty().map { it.name } + info.receivers.orEmpty().map { it.name }

        assertEquals(emptyList<String>(), components.filter { "datatransport" in it })
    }
}
