package com.kalos.app.feature.nutrition

import android.content.Context
import android.content.pm.ComponentInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kalos.app.feature.nutrition.scan.PackageCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Lire un code-barres sur le téléphone, sans composant de Google : les deux moitiés d'une même promesse. */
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

    private fun Bitmap.turned(degrees: Float): Bitmap {
        val side = maxOf(width, height) * 3 / 2
        return Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { b ->
            Canvas(b).apply { drawColor(Color.WHITE); rotate(degrees, side / 2f, side / 2f) }
                .drawBitmap(this, (side - width) / 2f, (side - height) / 2f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
    }

    /** Un paquet se présente rarement droit : quel que soit son angle, l'une des inclinaisons essayées le lit. */
    @Test
    fun aPackageIsReadAtAnyAngle() {
        val reader = PackageCodeReader()
        val unread = (0 until 180 step 10).filter { angle ->
            val seen = ean13("3017620422003").turned(angle.toFloat())
            listOf(0f, 22f, 45f, 67f).none { reader.readTilted(seen, it) == "3017620422003" }
        }

        assertEquals(emptyList<Int>(), unread)
    }

    @Test
    fun aCodeCountsOnceReadTwice() {
        val reader = PackageCodeReader()

        assertNull(reader.confirm("3017620422003"))
        assertNull(reader.confirm(null))
        assertEquals("3017620422003", reader.confirm("3017620422003"))
        assertNull(reader.confirm("4902030187590"))
    }

    @Test
    fun noGoogleComponentIsEmbedded() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val flags = PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or PackageManager.GET_ACTIVITIES
        val info = context.packageManager.getPackageInfo(context.packageName, flags)
        val components = listOf<Array<out ComponentInfo>?>(info.services, info.receivers, info.providers, info.activities)
            .flatMap { group -> group.orEmpty().map { it.name } }

        assertEquals(emptyList<String>(), components.filter { it.startsWith("com.google.") })
    }
}
