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

sealed class PrintResult {
    object Success      : PrintResult()
    object NoPaper      : PrintResult()
    object Busy         : PrintResult()
    object Overheat     : PrintResult()
    object NotAvailable : PrintResult()
    data class Error(val message: String) : PrintResult()
}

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

        /** Minimum milliseconds between successive print jobs. */
        private const val PRINT_COOLDOWN_MS = 3_000L
    }

    private var moduleManager : NSDKModuleManager? = null
    private var printer       : Printer?           = null
    private var initialized   = false

    /** Epoch millis of when the last print job was started. 0 = never printed. */
    @Volatile private var lastPrintStartedAt: Long = 0L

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

    suspend fun printTransactionReceipt(
        receipt: TransactionReceiptData,
        copyLabel: String? = null
    ): PrintResult =
        withContext(Dispatchers.IO) {
            val logo = downloadLogo()
            print(buildReceiptBitmap(receipt, logo, copyLabel), skipCooldown = false)
        }

    suspend fun printEntryTicket(ticket: EntryTicketData): PrintResult =
        withContext(Dispatchers.IO) { print(buildTicketBitmap(ticket), skipCooldown = true) }

    // ── Logo download ─────────────────────────────────────────────────────────

    private fun downloadLogo(): Bitmap? = try {
        val conn = (java.net.URL(LOGO_URL).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 8000; instanceFollowRedirects = true; connect()
        }
        if (conn.responseCode == 200) BitmapFactory.decodeStream(conn.inputStream) else null
    } catch (e: Exception) { Log.w(TAG, "Logo error: ${e.message}"); null }

    // ── Core print with cooldown guard ────────────────────────────────────────

    private suspend fun print(bitmap: Bitmap, skipCooldown: Boolean = false): PrintResult {
        val p = printer
        if (!initialized || p == null) return PrintResult.NotAvailable

        // ── Cooldown: reject if a job was started less than PRINT_COOLDOWN_MS ago ──
        // This prevents operators from double-tapping Print and queueing two jobs.
        // Entry tickets skip this cooldown to allow rapid sequential printing.
        val now     = System.currentTimeMillis()
        val elapsed = now - lastPrintStartedAt
        if (!skipCooldown && lastPrintStartedAt > 0L && elapsed < PRINT_COOLDOWN_MS) {
            val remaining = ((PRINT_COOLDOWN_MS - elapsed) / 1000) + 1
            Log.d(TAG, "Print rejected — cooldown active (${remaining}s remaining)")
            return PrintResult.Error("Please wait ${remaining}s before printing again.")
        }
        lastPrintStartedAt = now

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
            // Reset cooldown if print failed — allow immediate retry for hardware errors
            if (result !is PrintResult.Success) {
                lastPrintStartedAt = 0L
            } else {
                devicePreferences.saveLastPrintTime(
                    java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm  dd/MM/yyyy"))
                )
            }
            result
        } catch (e: Exception) {
            lastPrintStartedAt = 0L   // allow retry after unexpected exception
            Log.e(TAG, "Print exception: ${e.message}")
            PrintResult.Error(e.message ?: "Print failed")
        }
    }

    // ── Receipt builder ───────────────────────────────────────────────────────

    private fun buildReceiptBitmap(
        d: TransactionReceiptData,
        logo: Bitmap?,
        copyLabel: String? = null
    ): Bitmap {
        val lines = mutableListOf<L>()
        lines += L.Logo(logo)
        lines += L.MedCenter("National Parks and")
        lines += L.MedCenter("Wildlife Management")
        lines += L.SmallCenter(d.address)
        lines += L.SmallCenter("TIN: ${d.tin}")
        lines += L.SmallCenter("VAT Reg: ${d.vatReg}")
        lines += L.SmallCenter("Official Receipt")
        lines += L.SmallCenter("VAT ${d.vatRate}% Inclusive")
        if (!copyLabel.isNullOrBlank()) {
            lines += L.Divider
            lines += L.MedCenter(copyLabel)
        }
        lines += L.Divider
        lines += L.Row("Ref :",        d.ref)
        if (d.receiptNo.isNotBlank()) lines += L.Row("Receipt No :", d.receiptNo)
        lines += L.Row("Marshal :",   d.marshalName)
        lines += L.Row("Shift :",    d.shiftId)
        lines += L.Row("Date :",     d.date)
        lines += L.Row("Time :",     d.time)
        lines += L.Divider
        lines += L.Bold("BUYER", "")
        lines += L.Row("Name :", d.customerName ?: "Walk-in")
        if (!d.buyerTin.isNullOrBlank())    lines += L.Row("TIN :",     d.buyerTin)
        if (!d.buyerVatReg.isNullOrBlank()) lines += L.Row("VAT Reg :", d.buyerVatReg)
        if (d.vehiclePlate.isNotBlank()) {
            lines += L.Divider
            lines += L.Bold("VEHICLE", "")
            lines += L.Row("Plate :",      d.vehiclePlate)
            val makeModel = listOf(d.vehicleMake, d.vehicleModel).filter { it.isNotBlank() }.joinToString(" ")
            if (makeModel.isNotBlank()) lines += L.Row("Make/Model :", makeModel)
            if (d.vehicleColour.isNotBlank()) lines += L.Row("Colour :", d.vehicleColour)
        }
        lines += L.Divider
        if (!d.bookingNumber.isNullOrBlank()) {
            // ── Booking section ───────────────────────────────────────────────
            val bookingHeader = if (!d.customerName.isNullOrBlank())
                "Booking #${d.bookingNumber} \u2014 ${d.customerName}"
            else "Booking #${d.bookingNumber}"
            lines += L.Bold(bookingHeader, "")
            val accom = d.bookingSubTotal ?: 0.0
            val cons  = d.bookingConservationFee ?: 0.0
            if (accom > 0) lines += L.Row("Accommodation",    "${d.currency} ${"%.2f".format(accom)}")
            if (cons  > 0) lines += L.Row("Conservation Fee", "${d.currency} ${"%.2f".format(cons)}")
            lines += L.Divider
            // Backward tax calculation matching booking system formula (Image 3)
            // Accommodation: VAT 15.5% + Levy 2% inclusive → divisor = 1.175
            // Conservation:  Levy 2% only                  → divisor = 1.02
            val levyDiv    = 1.0 + d.tourismLevyRate / 100.0
            val vatDiv     = levyDiv + d.bookingVatRate / 100.0
            val netAccom   = if (accom > 0) accom / vatDiv  else 0.0
            val netCons    = if (cons  > 0) cons  / levyDiv else 0.0
            val netAmount  = netAccom + netCons
            val levyAmount = netAmount * (d.tourismLevyRate / 100.0)
            val vatAmount  = netAccom  * (d.bookingVatRate  / 100.0)
            lines += L.Row("Net Amount",                                  "${d.currency} ${"%.2f".format(netAmount)}")
            lines += L.Row("Tourism Levy (${d.tourismLevyRate.toInt()}%)", "${d.currency} ${"%.2f".format(levyAmount)}")
            lines += L.Row("VAT (${d.bookingVatRate}%)",                  "${d.currency} ${"%.2f".format(vatAmount)}")
        } else {
            // ── Standard items ────────────────────────────────────────────────
            d.items.forEach { lines += L.Item(it.description, it.qty, it.unitPrice, it.total) }
            lines += L.Divider
            lines += L.Row("Sub Total",              "${d.currency} ${d.subTotal}")
            lines += L.Row("VAT (${d.vatRate}% Inc)", "${d.currency} ${d.vatAmount}")
        }
        lines += L.Divider
        lines += L.Bold("TOTAL",                 "${d.currency} ${d.total}")
        d.payments.forEach { pmt -> lines += L.Row(pmt.type.replace("_", " "), "${pmt.currency} ${pmt.amount}") }
        lines += L.Row("PAID", "${d.currency} ${d.total}")
        if (d.changeAmount.isNotBlank()) lines += L.Row("CHANGE", "${d.currency} ${d.changeAmount}")
        lines += L.Divider

        // ── Part Payment section ──────────────────────────────────────────────
        if (!d.ppaRef.isNullOrBlank()) {
            val ppaHeader = if (d.ppaFullyPaid) "PART PAYMENT - FULLY SETTLED" else "PART PAYMENT"
            lines += L.MedCenter(ppaHeader)
            lines += L.Divider
            lines += L.Row("Account:",      d.ppaRef)
            d.ppaInstalmentNo?.let { lines += L.Row("Instalment:", "#$it") }
            // Show tendered currency if non-USD
            val isNonUsd = d.ppaTenderCurrency != null && d.ppaTenderCurrency != "USD" && d.ppaTenderAmount != null
            if (isNonUsd) {
                lines += L.Row("This Payment:", "${d.ppaTenderCurrency} ${String.format("%.2f", d.ppaTenderAmount)}")
                lines += L.Row("  (Rate ${String.format("%.4f", d.ppaExchangeRate ?: 1.0)}):", "USD ${d.total}")
            } else {
                lines += L.Row("This Payment:",  "${d.currency} ${d.total}")
            }
            d.ppaTotalPaid?.let    { lines += L.Row("Paid to Date:",  "${d.currency} ${String.format("%.2f", it)}") }
            d.ppaOutstanding?.let  {
                val outLabel = if (d.ppaFullyPaid) "FULLY SETTLED" else "${d.currency} ${String.format("%.2f", it)}"
                lines += L.Bold("Outstanding:", outLabel)
            }
            lines += L.Divider
        }

        if (d.qrContent.isNotBlank()) {
            lines += L.QR(d.qrContent)
            lines += L.SmallCenter("Verify receipt manually at")
            lines += L.SmallCenter("https://fdms.zimra.co.zw")
        }
        lines += L.Divider
        // ── ZIMRA Fiscal block (after QR, matching FDMS receipt standard) ───
        if (d.fiscalDeviceId.isNotBlank())         lines += L.Row("Device ID :",         d.fiscalDeviceId)
        if (d.fiscalDayNo.isNotBlank())            lines += L.Row("Fiscal Day No :",     d.fiscalDayNo)
        if (d.fiscalVerificationCode.isNotBlank()) lines += L.Row("Code :",              d.fiscalVerificationCode)
        if (d.zimraInvoiceNo.isNotBlank())         lines += L.Row("Fiscal Receipt ID :", d.zimraInvoiceNo)
        if (!d.fiscalFailedReason.isNullOrBlank()) {
            lines += L.SmallCenter("-- Fiscalization Failed --")
            lines += L.SmallCenter(d.fiscalFailedReason)
        }
        lines += L.Divider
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
        if (t.txRef.isNotBlank())   lines += L.Row("Ref:",     t.txRef)
        lines += L.Divider
        // QR code — same ZIMRA verify URL as the main receipt
        if (t.qrContent.isNotBlank()) {
            lines += L.QR(t.qrContent)
            lines += L.SmallCenter("Scan to verify at fdms.zimra.co.zw")
        } else if (t.receiptNo.isNotBlank()) {
            lines += L.SmallCenter("Receipt: ${t.receiptNo}")
        }
        lines += L.Divider
        lines += L.SmallCenter("Valid for date of issue only")
        lines += L.Spacer
        return render(lines)
    }

    // ── Renderer (unchanged) ──────────────────────────────────────────────────

    private fun render(lines: List<L>): Bitmap {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        var h = 24
        lines.forEach { l ->
            h += when (l) {
                is L.Logo        -> if (l.bm != null) { val w = minOf(l.bm.width, LOGO_W); (l.bm.height * w.toFloat() / l.bm.width).toInt() + 16 } else 0
                is L.BigCenter   -> (TXT_LG + GAP).toInt()
                is L.MedCenter   -> (TXT_MD + GAP).toInt()
                is L.SmallCenter -> (TXT_SM + GAP).toInt()
                is L.Row         -> (TXT_MD + GAP).toInt()
                is L.Bold        -> (TXT_MD + 4 + GAP).toInt()
                is L.LabelValue  -> (((TXT_SM - 2f) + GAP) * 2 + 4f).toInt()
                is L.SmallRow    -> (TXT_SM + GAP - 2f).toInt()
                is L.Item        -> ((TXT_SM + GAP) * 2).toInt()
                is L.Divider, is L.DashedDivider -> 14
                is L.Spacer      -> 16
                is L.QR          -> 196
            }
        }
        val bmp    = Bitmap.createBitmap(PRINT_W, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        var y = 16f
        lines.forEach { l ->
            when (l) {
                is L.Logo -> { if (l.bm != null) { val w = minOf(l.bm.width, LOGO_W); val lh = (l.bm.height * w.toFloat() / l.bm.width).toInt(); canvas.drawBitmap(Bitmap.createScaledBitmap(l.bm, w, lh, true), ((PRINT_W - w) / 2f), y, paint); y += lh + 8f } }
                is L.BigCenter   -> { paint.textSize = TXT_LG; paint.typeface = Typeface.DEFAULT_BOLD; paint.color = Color.BLACK; paint.textAlign = Paint.Align.CENTER; y += TXT_LG; canvas.drawText(l.text, PRINT_W / 2f, y, paint); y += GAP }
                is L.MedCenter   -> { paint.textSize = TXT_MD; paint.typeface = Typeface.DEFAULT_BOLD; paint.color = Color.BLACK; paint.textAlign = Paint.Align.CENTER; y += TXT_MD; canvas.drawText(l.text, PRINT_W / 2f, y, paint); y += GAP }
                is L.SmallCenter -> { paint.textSize = TXT_SM; paint.typeface = Typeface.DEFAULT; paint.color = Color.BLACK; paint.textAlign = Paint.Align.CENTER; y += TXT_SM; canvas.drawText(l.text, PRINT_W / 2f, y, paint); y += GAP }
                is L.Row  -> { paint.textSize = TXT_MD; paint.typeface = Typeface.DEFAULT; paint.color = Color.BLACK; y += TXT_MD; paint.textAlign = Paint.Align.LEFT; canvas.drawText(l.label, 8f, y, paint); paint.textAlign = Paint.Align.RIGHT; canvas.drawText(l.value, PRINT_W - 8f, y, paint); y += GAP }
                is L.Bold -> { paint.textSize = TXT_MD + 2f; paint.typeface = Typeface.DEFAULT_BOLD; paint.color = Color.BLACK; y += TXT_MD + 2f; paint.textAlign = Paint.Align.LEFT; canvas.drawText(l.label, 8f, y, paint); paint.textAlign = Paint.Align.RIGHT; canvas.drawText(l.value, PRINT_W - 8f, y, paint); y += GAP + 4f }
                is L.SmallRow -> {
                    // Both label and value at TXT_SM-2 (16px) — compact, same size, fits long values
                    paint.textSize = TXT_SM - 2f; paint.color = Color.BLACK; y += (TXT_SM - 2f)
                    paint.textAlign = Paint.Align.LEFT; paint.typeface = Typeface.DEFAULT
                    canvas.drawText(l.label, 8f, y, paint)
                    paint.textAlign = Paint.Align.RIGHT; paint.typeface = Typeface.DEFAULT_BOLD
                    canvas.drawText(l.value, PRINT_W - 8f, y, paint)
                    y += GAP - 2f
                }
                is L.LabelValue -> {
                    // Label line — small grey
                    paint.textSize = TXT_SM - 2f; paint.typeface = Typeface.DEFAULT; paint.color = Color.GRAY
                    paint.textAlign = Paint.Align.LEFT; y += (TXT_SM - 2f)
                    canvas.drawText(l.label, 8f, y, paint); y += GAP
                    // Value line — small bold centered (reduced size so long codes fit on one line)
                    paint.textSize = TXT_SM - 2f; paint.typeface = Typeface.DEFAULT_BOLD; paint.color = Color.BLACK
                    paint.textAlign = Paint.Align.CENTER; y += (TXT_SM - 2f)
                    canvas.drawText(l.value, PRINT_W / 2f, y, paint); y += GAP + 2f
                }
                is L.Item -> { paint.color = Color.BLACK; paint.textSize = TXT_SM; paint.textAlign = Paint.Align.LEFT; paint.typeface = Typeface.DEFAULT_BOLD; y += TXT_SM; canvas.drawText(l.desc, 8f, y, paint); y += GAP; paint.typeface = Typeface.DEFAULT; y += TXT_SM; paint.textAlign = Paint.Align.LEFT; canvas.drawText("  ${l.qty}x ${l.unit}", 8f, y, paint); paint.textAlign = Paint.Align.RIGHT; canvas.drawText(l.total, PRINT_W - 8f, y, paint); y += GAP }
                is L.Divider -> { paint.color = Color.BLACK; paint.strokeWidth = 1f; y += 7f; canvas.drawLine(8f, y, PRINT_W - 8f, y, paint); y += 7f }
                is L.DashedDivider -> { paint.color = Color.LTGRAY; paint.strokeWidth = 2f; paint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(10f, 10f), 0f); y += 7f; canvas.drawLine(8f, y, PRINT_W - 8f, y, paint); y += 7f; paint.pathEffect = null }
                is L.Spacer -> { y += 16f }
                is L.QR     -> { try { val sz = 180; val hints = java.util.EnumMap<com.google.zxing.EncodeHintType, Any>(com.google.zxing.EncodeHintType::class.java); hints[com.google.zxing.EncodeHintType.MARGIN] = 1; val matrix = com.google.zxing.MultiFormatWriter().encode(l.content, com.google.zxing.BarcodeFormat.QR_CODE, sz, sz, hints); val qrBm = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888); for (x in 0 until sz) for (yy in 0 until sz) qrBm.setPixel(x, yy, if (matrix[x, yy]) Color.BLACK else Color.WHITE); canvas.drawBitmap(qrBm, ((PRINT_W - sz) / 2f), y, paint); y += sz + 8f } catch (_: Exception) { y += 8f } }
            }
        }
        return bmp
    }

    private sealed class L {
        data class Logo(val bm: Bitmap?)                                         : L()
        data class BigCenter(val text: String)                                   : L()
        data class MedCenter(val text: String)                                   : L()
        data class SmallCenter(val text: String)                                 : L()
        data class Row(val label: String, val value: String)                     : L()
        data class Bold(val label: String, val value: String)                    : L()
        data class LabelValue(val label: String, val value: String)              : L()  // label line + value line
        data class Item(val desc: String, val qty: Int, val unit: String, val total: String) : L()
        data class QR(val content: String)                                       : L()
        data class SmallRow(val label: String, val value: String)                : L()
        object Divider       : L()
        object DashedDivider : L()
        object Spacer        : L()
    }
}

data class TransactionReceiptData(
    val ref: String, val date: String, val time: String,
    val stationName: String, val marshalName: String, val customerName: String?,
    val items: List<ReceiptItem>, val currency: String = "USD",
    val subTotal: String, val vatRate: String, val vatAmount: String, val total: String,
    val payments: List<ReceiptPayment>, val shiftId: String = "",
    val qrContent: String = "",
    val receiptNo: String = "",           // FDMS receipt number e.g. "REC-7549769"
    val fiscalVerificationCode: String = "",
    val fiscalDeviceId: String = "",
    val fiscalDayNo: String = "",
    val fiscalOperationId: String = "",
    val zimraInvoiceNo: String = "", val changeAmount: String = "",
    val isFiscalized: Boolean = false,
    // Set when fiscalStatus == "FAILED" — printed on receipt so hard copy reflects failure
    val fiscalFailedReason: String? = null,
    // Vehicle details — blank when not recorded
    val vehiclePlate : String = "",
    val vehicleMake  : String = "",
    val vehicleModel : String = "",
    val vehicleColour: String = "",
    // Organisation header details
    val address : String = "P.O. Box CY140, Causeway, Harare, Zimbabwe",
    val tin      : String = "220094391",
    val vatReg   : String = "2000101822",
    // Buyer details — populated from selected customer when available
    val buyerTin    : String? = null,
    val buyerVatReg : String? = null,
    // Booking fields — null for regular transactions
    val bookingNumber          : String? = null,
    val bookingSubTotal        : Double? = null,
    val bookingConservationFee : Double? = null,
    val tourismLevyRate        : Double  = 2.0,    // default from backend config
    val bookingVatRate         : Double  = 15.5,   // default from backend config
    // Part Payment fields — null for regular transactions
    val ppaRef             : String? = null,
    val ppaInstalmentNo    : Int?    = null,
    val ppaTotalPaid       : Double? = null,
    val ppaOutstanding     : Double? = null,
    val ppaFullyPaid       : Boolean = false,
    val ppaTenderAmount    : Double? = null,  // raw tendered (non-USD)
    val ppaTenderCurrency  : String? = null,  // tendered currency
    val ppaExchangeRate    : Double? = null,  // rate at time of payment
)
data class ReceiptItem(val description: String, val qty: Int, val unitPrice: String, val total: String)
data class ReceiptPayment(val type: String, val currency: String, val amount: String)
data class EntryTicketData(
    val ticketNo    : String,
    val parkName    : String,
    val date        : String,
    val entryType   : String,
    val vehiclePlate: String? = null,
    val txRef       : String  = "",   // unique ticket reference printed as Ref
    val receiptNo   : String  = "",   // fiscal receipt number
    val qrContent   : String  = ""    // ZIMRA verify URL — same as main receipt QR
)