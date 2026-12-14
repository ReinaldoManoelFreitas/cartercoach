package com.cartercoach.tv.server

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

object QrCode {
    fun gerar(texto: String, tamanho: Int = 512): Bitmap {
        val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, tamanho, tamanho, mapOf(EncodeHintType.MARGIN to 1))
        val pixels = IntArray(tamanho * tamanho) { i ->
            if (matriz[i % tamanho, i / tamanho]) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, tamanho, tamanho, Bitmap.Config.ARGB_8888)
    }
}
