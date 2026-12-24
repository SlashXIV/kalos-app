package com.kalos.app.feature.nutrition.scan

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import zxingcpp.BarcodeReader
import zxingcpp.BarcodeReader.Format

/**
 * Lit les codes des emballages (EAN, UPC) sur les images de la caméra, entièrement sur le téléphone.
 *
 * zxing-cpp ne lit qu'un code presque droit : chaque image est donc regardée telle quelle, puis
 * inclinée, d'un angle différent à chaque fois. Mesuré sur 215 photos nettes : 191 codes lus droits,
 * 206 avec les angles. Pas thread-safe : une image à la fois.
 */
internal class PackageCodeReader {

    private val reader = BarcodeReader(
        BarcodeReader.Options(
            formats = setOf(Format.EAN_13, Format.EAN_8, Format.UPC_A, Format.UPC_E),
            tryHarder = true,
            tryRotate = true,  // un quart de tour en plus : trois inclinaisons couvrent tous les angles
            tryDownscale = true,
        ),
    )
    private var frames = 0
    private var last: String? = null

    /** Le code, une fois lu deux fois à l'identique : une image trompeuse ne suffit pas à ouvrir un autre produit. */
    fun read(image: ImageProxy): String? = confirm(
        reader.read(image).code() ?: readTilted(image.toBitmap(), TILTS[frames++ % TILTS.size]),
    )

    /** À demi-taille : l'inclinaison coûte quatre fois moins, et lit presque aussi bien. */
    fun readTilted(image: Bitmap, degrees: Float): String? {
        val tilt = Matrix().apply { postScale(0.5f, 0.5f); postRotate(degrees) }
        return reader.read(Bitmap.createBitmap(image, 0, 0, image.width, image.height, tilt, true)).code()
    }

    fun confirm(code: String?): String? {
        if (code == null) return null
        val again = code == last
        last = code
        return code.takeIf { again }
    }

    private fun List<BarcodeReader.Result>.code(): String? = firstNotNullOfOrNull { r -> r.text?.takeIf { it.isNotBlank() } }

    private companion object {
        val TILTS = floatArrayOf(22f, 45f, 67f)
    }
}
