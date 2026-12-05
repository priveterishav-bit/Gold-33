package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import com.example.data.model.UpiPayee
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.net.URLDecoder
import kotlin.coroutines.resume
import kotlin.math.roundToLong

object UpiQrParser {

    data class BankInfo(val bankName: String, val shortCode: String)

    private val bankHandleMap = mapOf(
        "okicici" to BankInfo("ICICI Bank", "ICICI"),
        "icici" to BankInfo("ICICI Bank", "ICICI"),
        "oksbi" to BankInfo("State Bank of India", "SBI"),
        "sbi" to BankInfo("State Bank of India", "SBI"),
        "ptsbi" to BankInfo("State Bank of India", "SBI"),
        "okaxis" to BankInfo("Axis Bank", "AXIS"),
        "axisbank" to BankInfo("Axis Bank", "AXIS"),
        "axl" to BankInfo("Axis Bank", "AXIS"),
        "ptaxis" to BankInfo("Axis Bank", "AXIS"),
        "okhdfcbank" to BankInfo("HDFC Bank", "HDFC"),
        "hdfcbank" to BankInfo("HDFC Bank", "HDFC"),
        "pthdfc" to BankInfo("HDFC Bank", "HDFC"),
        "ybl" to BankInfo("Yes Bank (PhonePe)", "YES"),
        "ibl" to BankInfo("IndusInd Bank", "INDUS"),
        "paytm" to BankInfo("Paytm Payments Bank", "PAYTM"),
        "upi" to BankInfo("BHIM NPCI", "BHIM"),
        "kotak" to BankInfo("Kotak Mahindra Bank", "KOTAK"),
        "apl" to BankInfo("Amazon Pay (Axis)", "AMZN"),
        "abfspay" to BankInfo("Axis Bank", "AXIS"),
        "barodampay" to BankInfo("Bank of Baroda", "BOB"),
        "swiftpay" to BankInfo("HDFC Bank", "HDFC")
    )

    fun detectBankFromUpiId(upiId: String): BankInfo {
        val handle = upiId.substringAfter("@", "").lowercase().trim()
        if (handle.isEmpty()) return BankInfo("UPI Linked Bank", "UPI")
        bankHandleMap[handle]?.let { return it }
        val cleanCode = handle.take(5).uppercase()
        return BankInfo("${handle.replaceFirstChar { it.uppercase() }} Bank", cleanCode)
    }

    fun isIncomingPaymentPayload(raw: String): Boolean {
        val trimmed = raw.trim().lowercase()
        return trimmed.startsWith("swiftpay://receive") ||
            trimmed.startsWith("upi://collect") ||
            trimmed.contains("mode=receive") ||
            trimmed.contains("receive=true")
    }

    fun parseRawPayload(raw: String): UpiPayee? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith("upi://", ignoreCase = true) ||
            trimmed.startsWith("swiftpay://receive", ignoreCase = true)
        ) {
            return parseUpiUri(trimmed)
        }

        // Plain UPI ID (e.g., merchant@okicici)
        if (trimmed.contains("@") && !trimmed.contains(" ")) {
            val cleanId = trimmed.lowercase()
            val localPart = cleanId.substringBefore("@")
                .replace(".", " ")
                .replace("_", " ")
                .split(" ")
                .filter { it.isNotBlank() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { it.uppercase() }
                }.ifBlank { "Verified Payee" }
            val bank = detectBankFromUpiId(cleanId)
            return UpiPayee(
                name = localPart,
                bankingName = localPart.uppercase(),
                upiId = cleanId,
                bankName = bank.bankName,
                bankShortCode = bank.shortCode,
                isVerified = true
            )
        }

        // 10-digit Indian mobile number
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.length == 10 || (digitsOnly.length == 12 && digitsOnly.startsWith("91"))) {
            val phone10 = digitsOnly.takeLast(10)
            val upiId = "$phone10@swiftpay"
            return UpiPayee(
                name = "+91 $phone10",
                bankingName = "MOBILE USER ($phone10)",
                upiId = upiId,
                bankName = "HDFC Bank",
                bankShortCode = "HDFC",
                isVerified = true
            )
        }

        return null
    }

    private fun parseUpiUri(uriString: String): UpiPayee? {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val query = uri.encodedQuery ?: return null

        val params = mutableMapOf<String, String>()
        query.split("&").forEach { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val key = pair.substring(0, idx).lowercase()
                val rawVal = pair.substring(idx + 1)
                val decoded = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
                params[key] = decoded
            }
        }

        val pa = params["pa"]?.trim()?.takeIf { it.contains("@") } ?: return null
        val pnRaw = params["pn"]?.trim().orEmpty()
        val displayName = if (pnRaw.isNotEmpty()) {
            pnRaw
        } else {
            pa.substringBefore("@").replaceFirstChar { it.uppercase() }
        }
        val mc = params["mc"]?.trim().orEmpty()
        val tn = params["tn"]?.trim().orEmpty()
        val amPaise = params["am"]?.toDoubleOrNull()?.let { (it * 100.0).roundToLong() }
            ?.takeIf { it > 0L }

        val bank = detectBankFromUpiId(pa)

        return UpiPayee(
            name = displayName,
            bankingName = displayName.uppercase(),
            upiId = pa,
            bankName = bank.bankName,
            bankShortCode = bank.shortCode,
            merchantCode = mc,
            prefilledAmountPaise = amPaise,
            note = tn,
            isVerified = true
        )
    }

    fun generateQrBitmap(payload: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    suspend fun decodeQrFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = loadScaledBitmap(context, uri) ?: return@withContext null
        try {
            decodeWithMlKit(bitmap) ?: decodeWithZxing(bitmap)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1024) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }

    private suspend fun decodeWithMlKit(bitmap: Bitmap): String? =
        suspendCancellableCoroutine { cont ->
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
            val scanner = BarcodeScanning.getClient(options)
            val image = InputImage.fromBitmap(bitmap, 0)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                    if (cont.isActive) cont.resume(raw)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    private fun decodeWithZxing(bitmap: Bitmap): String? {
        return runCatching {
            val width = bitmap.width
            val height = bitmap.height
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val source = RGBLuminanceSource(width, height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(DecodeHintType.TRY_HARDER to true)
            QRCodeReader().decode(binaryBitmap, hints).text
        }.getOrNull()
    }
}
