package com.lollifin.app.util

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

object QuickConnectQrUtils {

    fun buildQuickConnectPayload(code: String): String {
        val clean = code.trim().uppercase()
        return "lollifin://quickconnect?code=${Uri.encode(clean)}"
    }

    /**
     * Extrae el código de Conexión rápida desde un payload URI ("lollifin://quickconnect?code=..."),
     * un parámetro URL "?code=...", o texto plano / alfanumérico escaneado.
     */
    fun extractQuickConnectCode(rawContent: String): String? {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return null

        val uriCode = runCatching {
            val uri = Uri.parse(trimmed)
            uri.getQueryParameter("code")?.trim()
        }.getOrNull()
        if (!uriCode.isNullOrEmpty()) {
            val sanitized = uriCode.replace(" ", "").uppercase()
            if (sanitized.length in 4..12 && sanitized.all { it.isLetterOrDigit() }) {
                return sanitized
            }
        }

        val compact = trimmed.replace(" ", "").uppercase()
        if (compact.length in 4..12 && compact.all { it.isLetterOrDigit() }) {
            return compact
        }

        val regexMatch = Regex("""\b([A-Za-z0-9]{6,10})\b""").find(trimmed)?.groupValues?.getOrNull(1)
        return regexMatch?.uppercase()
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): ImageBitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE
                }
            }
            Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888).asImageBitmap()
        }.getOrNull()
    }
}
