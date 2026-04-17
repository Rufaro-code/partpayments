package com.zimparkspos.mobile.core.printer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.util.Log
import com.newland.nsdk.core.api.common.ModuleType
import com.newland.nsdk.core.api.internal.NSDKModuleManager
import com.newland.nsdk.core.api.internal.printer.Printer
import com.newland.nsdk.core.api.internal.printer.PrintingParameters
import com.newland.nsdk.core.api.internal.printer.PrintingResultListener
import com.newland.nsdk.core.internal.NSDKModuleManagerImpl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

// ─── Print result ─────────────────────────────────────────────────────────────
sealed class PrintResult {
    object Success      : PrintResult()
    object NoPaper      : PrintResult()
    object Busy         : PrintResult()
    object Overheat     : PrintResult()
    object NotAvailable : PrintResult()
    data class Error(val message: String) : PrintResult()
}

// ─── Printer Manager ──────────────────────────────────────────────────────────
@Singleton
class PrinterManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val devicePreferences: com.zimparkspos.mobile.core.device.DevicePreferences
) {
    companion object {
        private const val TAG        = "PrinterManager"
        private const val PRINT_W    = 384
        private const val TXT_LG     = 28f
        private const val TXT_MD     = 22f
        private const val TXT_SM     = 18f
        private const val GAP        = 8f
        private const val LOGO_URL   = "https://www.zimparks.org.zw/media/2020/04/ZimParks_Logo.png"
        private const val LOGO_W     = 120
    }

    private var moduleManager : NSDKModuleManager? = null
    private var printer       : Printer?           = null
    private var initialized   = false

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    fun init() {
        if (initialized) return
        if (!isNewland()) { Log.d(TAG, "Not a Newland device — printer disabled"); return }
        try {
            moduleManager = NSDKModuleManagerImpl.getInstance()
            moduleManager!!.init(context)
            printer     = moduleManager!!.getModule(ModuleType.PRINTER) as? Printer
            initialized = printer != null
            Log.d(TAG, "PrinterManager initialized — printer=$initialized")
        } catch (e: Exception) {
            Log.w(TAG, "Printer init failed: ${e.message}")
            initialized = false
        }
    }

    fun destroy() {
        try { moduleManager?.destroy() } catch (_: Exception) {}
        initialized = false; printer = null
    }

    private fun isNewland() =
        Build.MANUFACTURER.contains("newland", ignoreCase = true) ||
                Build.BRAND.contains("newland", ignoreCase = true) ||
                Build.MODEL.contains("N910", ignoreCase = true)

    fun getPrinterStatus(): String {
        val p = printer
        if (!initialized || p == null) return "OFFLINE"
        return try { p.getStatus().name } catch (_: Exception) { "OFFLINE" }
    }

    // ── Public API ────────────────────────────────────────────────────────────

    suspend fun printTransactionReceipt(receipt: TransactionReceiptData): PrintResult =
        withContext(Dispatchers.IO) {
            // Download logo on IO thread — same thread as print
            val logo = downloadLogo()
            Log.d(TAG, "Logo for receipt: ${if (logo != null) "${logo.width}x${logo.height}" else "null (fallback)"}")
            print(buildReceiptBitmap(receipt, logo))
        }

    suspend fun printEntryTicket(ticket: EntryTicketData): PrintResult =
        withContext(Dispatchers.IO) { print(buildTicketBitmap(ticket)) }

    // ── Logo download ─────────────────────────────────────────────────────────

    private fun downloadLogo(): Bitmap? = try {
        val conn = (java.net.URL(LOGO_URL).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout          = 8000
            readTimeout             = 8000
            instanceFollowRedirects = true
            connect()
        }
        Log.d(TAG, "Logo HTTP ${conn.responseCode}")
        if (conn.responseCode == 200) BitmapFactory.decodeStream(conn.inputStream) else null
    } catch (e: Exception) { Log.w(TAG, "Logo error: ${e.message}"); null }

    // ── Core bitmap print ─────────────────────────────────────────────────────

    private suspend fun print(bitmap: Bitmap): PrintResult {
        val p = printer
        if (!initialized || p == null) return PrintResult.NotAvailable
        return try {
            Log.d(TAG, "Printing ${bitmap.width}x${bitmap.height}")
            when (p.getStatus().name) {
                "NO_PAPER" -> return PrintResult.NoPaper
                "OVERHEAT" -> return PrintResult.Overheat
                "BUSY"     -> return PrintResult.Busy
                "BAD"      -> return PrintResult.Error("Printer damaged")
            }
            val params = PrintingParameters().apply {
                startX              = 0
                expectedImageWidth  = PRINT_W
                expectedImageHeight = bitmap.height
            }
            val result = suspendCancellableCoroutine<PrintResult> { cont ->
                try {
                    p.printImage(bitmap, params, PrintingResultListener { code ->
                        when (code) {
                            0    -> { try { p.feedPaper() } catch (_: Exception) {}
                                cont.resume(PrintResult.Success) }
                            2    -> cont.resume(PrintResult.NoPaper)
                            4    -> cont.resume(PrintResult.Overheat)
                            8    -> cont.resume(PrintResult.Busy)
                            else -> cont.resume(PrintResult.Error("Code $code"))
                        }
                    })
                } catch (e: Exception) { cont.resume(PrintResult.Error(e.message ?: "Unknown")) }
            }
            if (result is PrintResult.Success) {
                devicePreferences.saveLastPrintTime(
                    java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm  dd/MM/yyyy")))
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "Print exception: ${e.message}")
            PrintResult.Error(e.message ?: "Print failed")
        }
    }

    // ── Receipt builder ───────────────────────────────────────────────────────

    private fun buildReceiptBitmap(d: TransactionReceiptData, logo: Bitmap?): Bitmap {
        val lines = mutableListOf<L>()

        // ── Header (matches preview exactly) ──────────────────────────────────
        lines += L.Logo(logo)                                          // logo 80dp centered
        lines += L.BigCenter("Zimbabwe National Parks")
        lines += L.SmallCenter("Official Receipt")
        lines += L.SmallCenter("VAT ${d.vatRate}% Inclusive")
        lines += L.Divider

        // ── Transaction meta ──────────────────────────────────────────────────
        lines += L.Row("Ref :",      d.ref)
        lines += L.Row("Operator :", d.operatorName)
        lines += L.Row("Shift :",    d.shiftId)
        lines += L.Row("Date :",     d.date)
        lines += L.Row("Time :",     d.time)
        lines += L.Row("Customer :", d.customerName ?: "Walk-in")
        lines += L.Divider

        // ── Items ─────────────────────────────────────────────────────────────
        d.items.forEach { lines += L.Item(it.description, it.qty, it.unitPrice, it.total) }
        lines += L.Divider

        // ── Totals ────────────────────────────────────────────────────────────
        lines += L.Row("Sub Total",               "USD ${d.subTotal}")
        lines += L.Row("VAT (${d.vatRate}% Inc)",  "USD ${d.vatAmount}")
        lines += L.Divider
        lines += L.Bold("TOTAL",                   "USD ${d.total}")

        // ── Payments ──────────────────────────────────────────────────────────
        d.payments.forEach { p ->
            lines += L.Row(p.type.replace("_", " "), "${p.currency} ${p.amount}")
        }
        lines += L.Row("PAID", "USD ${d.total}")
        if (d.changeAmount.isNotBlank()) lines += L.Row("CHANGE", "USD ${d.changeAmount}")
        lines += L.Divider

        // ── QR code ───────────────────────────────────────────────────────────
        if (d.qrContent.isNotBlank()) {
            lines += L.QR(d.qrContent)
            lines += L.SmallCenter("Verify receipt manually at")
            lines += L.SmallCenter("https://fdms.zimra.co.zw")
        }

        // ── Fiscal block (matches preview: Zimra Invoice, Device ID, Fiscal Day)
        lines += L.Divider
        if (d.fiscalCode.isNotBlank())
            lines += L.Row("Code :",             d.fiscalCode)  // local.properties
        if (d.zimraInvoiceNo.isNotBlank())
            lines += L.Row("Zimra Invoice No :", d.zimraInvoiceNo)  // local.properties fallback
        if (d.fiscalDeviceId.isNotBlank())
            lines += L.Row("Device ID :",        d.fiscalDeviceId)  // from transaction
        if (d.fiscalDayNo.isNotBlank())
            lines += L.Row("Fiscal Day :",       d.fiscalDayNo)     // from shiftId
        lines += L.Divider

        // ── Footer ────────────────────────────────────────────────────────────
        lines += L.SmallCenter("Thank you for visiting Zimbabwe National Parks!")
        lines += L.Spacer

        return render(lines)
    }

    private fun buildTicketBitmap(t: EntryTicketData): Bitmap {
        val lines = mutableListOf<L>()
        lines += L.BigCenter("ENTRY TICKET")
        lines += L.SmallCenter("Zimbabwe National Parks")
        lines += L.Divider
        lines += L.Row("Ticket No:", t.ticketNo)
        lines += L.Row("Park:",      t.parkName)
        lines += L.Row("Date:",      t.date)
        lines += L.Row("Type:",      t.entryType)
        if (t.vehiclePlate != null) lines += L.Row("Vehicle:", t.vehiclePlate)
        lines += L.Divider
        lines += L.SmallCenter("Valid for date of issue only")
        lines += L.Spacer
        return render(lines)
    }

    // ── Renderer ──────────────────────────────────────────────────────────────

    private fun render(lines: List<L>): Bitmap {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        // Height pass
        var h = 24
        lines.forEach { l ->
            h += when (l) {
                is L.Logo       -> if (l.bm != null) {
                    val w = minOf(l.bm.width, LOGO_W)
                    (l.bm.height * w.toFloat() / l.bm.width).toInt() + 16
                } else 0
                is L.BigCenter  -> (TXT_LG + GAP).toInt()
                is L.SmallCenter-> (TXT_SM + GAP).toInt()
                is L.Row        -> (TXT_MD + GAP).toInt()
                is L.Bold       -> (TXT_MD + 4 + GAP).toInt()
                is L.Item       -> ((TXT_SM + GAP) * 2).toInt()
                is L.Divider        -> 14
                is L.DashedDivider  -> 14
                is L.Spacer     -> 16
                is L.QR         -> 196
            }
        }

        val bmp    = Bitmap.createBitmap(PRINT_W, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        var y = 16f

        lines.forEach { l ->
            when (l) {
                is L.Logo -> {
                    if (l.bm != null) {
                        val w  = minOf(l.bm.width, LOGO_W)
                        val lh = (l.bm.height * w.toFloat() / l.bm.width).toInt()
                        canvas.drawBitmap(Bitmap.createScaledBitmap(l.bm, w, lh, true),
                            ((PRINT_W - w) / 2f), y, paint)
                        y += lh + 8f
                    }
                }
                is L.BigCenter -> {
                    paint.textSize = TXT_LG; paint.typeface = Typeface.DEFAULT_BOLD
                    paint.color = Color.BLACK; paint.textAlign = Paint.Align.CENTER
                    y += TXT_LG; canvas.drawText(l.text, PRINT_W / 2f, y, paint); y += GAP
                }
                is L.SmallCenter -> {
                    paint.textSize = TXT_SM; paint.typeface = Typeface.DEFAULT
                    paint.color = Color.BLACK; paint.textAlign = Paint.Align.CENTER
                    y += TXT_SM; canvas.drawText(l.text, PRINT_W / 2f, y, paint); y += GAP
                }
                is L.Row -> {
                    paint.textSize = TXT_MD; paint.typeface = Typeface.DEFAULT; paint.color = Color.BLACK
                    y += TXT_MD
                    paint.textAlign = Paint.Align.LEFT;  canvas.drawText(l.label, 8f, y, paint)
                    paint.textAlign = Paint.Align.RIGHT; canvas.drawText(l.value, PRINT_W - 8f, y, paint)
                    y += GAP
                }
                is L.Bold -> {
                    paint.textSize = TXT_MD + 2f; paint.typeface = Typeface.DEFAULT_BOLD; paint.color = Color.BLACK
                    y += TXT_MD + 2f
                    paint.textAlign = Paint.Align.LEFT;  canvas.drawText(l.label, 8f, y, paint)
                    paint.textAlign = Paint.Align.RIGHT; canvas.drawText(l.value, PRINT_W - 8f, y, paint)
                    y += GAP + 4f
                }
                is L.Item -> {
                    paint.color = Color.BLACK; paint.textSize = TXT_SM
                    paint.textAlign = Paint.Align.LEFT; paint.typeface = Typeface.DEFAULT_BOLD
                    y += TXT_SM; canvas.drawText(l.desc, 8f, y, paint); y += GAP
                    paint.typeface = Typeface.DEFAULT
                    y += TXT_SM
                    paint.textAlign = Paint.Align.LEFT;  canvas.drawText("  ${l.qty}x USD ${l.unit}", 8f, y, paint)
                    paint.textAlign = Paint.Align.RIGHT; canvas.drawText("USD ${l.total}", PRINT_W - 8f, y, paint)
                    y += GAP
                }
                is L.Divider -> {
                    paint.color = Color.BLACK; paint.strokeWidth = 1f
                    y += 7f; canvas.drawLine(8f, y, PRINT_W - 8f, y, paint); y += 7f
                }
                is L.DashedDivider -> {
                    paint.color = Color.LTGRAY; paint.strokeWidth = 2f
                    val dash = android.graphics.DashPathEffect(floatArrayOf(10f, 10f), 0f)
                    paint.pathEffect = dash
                    y += 7f; canvas.drawLine(8f, y, PRINT_W - 8f, y, paint); y += 7f
                    paint.pathEffect = null
                }
                is L.Spacer -> { y += 16f }
                is L.QR -> {
                    try {
                        val sz = 180
                        val hints = java.util.EnumMap<com.google.zxing.EncodeHintType, Any>(
                            com.google.zxing.EncodeHintType::class.java)
                        hints[com.google.zxing.EncodeHintType.MARGIN] = 1
                        val matrix = com.google.zxing.MultiFormatWriter().encode(
                            l.content, com.google.zxing.BarcodeFormat.QR_CODE, sz, sz, hints)
                        val qrBm = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
                        for (x in 0 until sz) for (yy in 0 until sz)
                            qrBm.setPixel(x, yy, if (matrix[x, yy]) Color.BLACK else Color.WHITE)
                        canvas.drawBitmap(qrBm, ((PRINT_W - sz) / 2f), y, paint)
                        y += sz + 8f
                    } catch (_: Exception) { y += 8f }
                }
            }
        }
        return bmp
    }

    // ── Line DSL ──────────────────────────────────────────────────────────────

    private sealed class L {
        data class Logo(val bm: Bitmap?)                                   : L()
        data class BigCenter(val text: String)                             : L()
        data class SmallCenter(val text: String)                           : L()
        data class Row(val label: String, val value: String)               : L()
        data class Bold(val label: String, val value: String)              : L()
        data class Item(val desc: String, val qty: Int,
                        val unit: String, val total: String)               : L()
        data class QR(val content: String)                                 : L()
        object Divider       : L()
        object DashedDivider : L()
        object Spacer        : L()
    }
}

// ─── Data models ──────────────────────────────────────────────────────────────

data class TransactionReceiptData(
    val ref           : String,
    val date          : String,
    val time          : String,
    val stationName   : String,
    val operatorName  : String,
    val customerName  : String?,
    val items         : List<ReceiptItem>,
    val subTotal      : String,
    val vatRate       : String,
    val vatAmount     : String,
    val total         : String,
    val payments      : List<ReceiptPayment>,
    val shiftId       : String  = "",
    val qrContent     : String  = "",
    val fiscalCode    : String  = "",   // BuildConfig.FISCAL_CODE (local.properties)
    val fiscalDeviceId: String  = "",   // registered device ID
    val fiscalDayNo   : String  = "",   // current shift ID
    val zimraInvoiceNo: String  = "",   // from BuildConfig.ZIMRA_INVOICE_NO (local.properties)
    val changeAmount  : String  = "",   // change given to customer
    val isFiscalized  : Boolean = false
)

data class ReceiptItem(val description: String, val qty: Int,
                       val unitPrice: String, val total: String)

data class ReceiptPayment(val type: String, val currency: String, val amount: String)

data class EntryTicketData(val ticketNo: String, val parkName: String, val date: String,
                           val entryType: String, val vehiclePlate: String? = null)