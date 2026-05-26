package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.printer.PrintResult
import com.zimparkspos.mobile.core.printer.PrinterManager
import com.zimparkspos.mobile.core.printer.ReceiptItem
import com.zimparkspos.mobile.core.printer.ReceiptPayment
import com.zimparkspos.mobile.core.printer.TransactionReceiptData
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreateCreditNoteRequest
import com.zimparkspos.mobile.data.remote.dto.EntryTransactionResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.CreditNoteRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.printer.EntryTicketData
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.repository.AppSettingsRepository
import com.zimparkspos.mobile.data.repository.PartPaymentRepository
import com.zimparkspos.mobile.data.remote.dto.PartPaymentDto
import kotlinx.coroutines.delay

data class TransactionDetailUiState(
    val transaction: TransactionResponse? = null,
    val isReceiptPrinted: Boolean = false,
    val isTicketsPrinted: Boolean = false,
    val entryTickets: List<EntryTransactionResponse> = emptyList(),
    val isLoading: Boolean = false,
    /* VOID_HIDDEN_START — void state field
    val isVoiding: Boolean = false,
    // VOID_HIDDEN_END */
    /* VOID_HIDDEN_START — void state field
    val showVoidDialog: Boolean = false,
    // VOID_HIDDEN_END */
    /* VOID_HIDDEN_START — void state field
    val voidReason: String = "",
    // VOID_HIDDEN_END */
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val showCreditNoteSheet: Boolean = false,
    val creditNoteReason: String = "",
    val creditNoteNoticeDate: String = "",
    val isIssuingCreditNote: Boolean = false,
    val orgTin    : String = "",
    val orgVatReg : String = "",
    // Part Payment data — populated when transaction is a PPA instalment
    val ppaDto       : PartPaymentDto? = null,
    val isLoadingPpa : Boolean = false
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val creditNoteRepository: CreditNoteRepository,
    private val sessionManager: SessionManager,
    private val devicePreferences: DevicePreferences,
    private val printerManager: PrinterManager,
    private val localRepo: FiscalDeviceLocalRepository,
    private val appSettingsRepository: AppSettingsRepository,
    private val partPaymentRepository: PartPaymentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState

    init {
        viewModelScope.launch {
            appSettingsRepository.syncSettings()
            val phoneSerial = devicePreferences.getPhoneSerial()
            val device = localRepo.getByPhoneSerial(phoneSerial)
            _uiState.value = _uiState.value.copy(
                orgTin    = device?.tin?.takeIf { it.isNotBlank() } ?: BuildConfig.ORG_TIN,
                orgVatReg = device?.vatNumber?.takeIf { it.isNotBlank() } ?: BuildConfig.ORG_VAT_REG
            )
        }
        viewModelScope.launch {
            sessionManager.doubleReceiptPrintFlow.collect { }
        }
    }

    fun loadTransaction(ref: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            when (val result = repository.getTransaction(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        transaction      = result.data,
                        isLoading        = false,
                        isReceiptPrinted = devicePreferences.isReceiptPrinted(ref),
                        isTicketsPrinted = devicePreferences.isEntryTicketsPrinted(ref)
                    )
                    if (result.data.hasEntry) loadEntryTickets(ref)
                    // If this is a Part Payment instalment, load the PPA details
                    val ppaRef = extractPpaRef(result.data)
                    if (ppaRef != null) loadPpaDetails(ppaRef)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false, errorMessage = result.exception.message
                )
                else -> {}
            }
        }
    }

    /** Extract PPA ref from item descriptions e.g. "Part Payment – PPA-3456789 · ..." */
    private fun extractPpaRef(tx: com.zimparkspos.mobile.data.remote.dto.TransactionResponse): String? {
        val pattern = Regex("PPA-\\d+")
        return tx.itemsList.firstNotNullOfOrNull { pattern.find(it.descr)?.value }
    }

    private fun loadPpaDetails(ppaRef: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingPpa = true)
            when (val result = partPaymentRepository.get(ppaRef)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    ppaDto = result.data, isLoadingPpa = false
                )
                else -> _uiState.value = _uiState.value.copy(isLoadingPpa = false)
            }
        }
    }

    private fun loadEntryTickets(ref: String) {
        viewModelScope.launch {
            when (val result = repository.getEntryTickets(ref)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(entryTickets = result.data)
                else -> {}
            }
        }
    }

    /* VOID_HIDDEN_START — void functions
    fun showVoidDialog() { _uiState.value = _uiState.value.copy(showVoidDialog = true) }
    fun dismissVoidDialog() { _uiState.value = _uiState.value.copy(showVoidDialog = false, voidReason = "") }
    fun onVoidReasonChange(reason: String) { _uiState.value = _uiState.value.copy(voidReason = reason) }
    fun voidTransaction() {
        val ref = _uiState.value.transaction?.ref ?: return
        val reason = _uiState.value.voidReason
        if (reason.isBlank()) { _uiState.value = _uiState.value.copy(errorMessage = "Please enter a reason for voiding."); return }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isVoiding = true, showVoidDialog = false)
            val username = sessionManager.getUsername() ?: ""
            when (val result = repository.voidTransaction(ref, reason, username)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(isVoiding = false, transaction = result.data, successMessage = "Transaction voided successfully.")
                is ApiResult.Error   -> _uiState.value = _uiState.value.copy(isVoiding = false, errorMessage = result.exception.message)
                else -> {}
            }
        }
    }
    VOID_HIDDEN_END */

    fun showCreditNoteSheet()    { _uiState.value = _uiState.value.copy(showCreditNoteSheet = true) }
    fun dismissCreditNoteSheet() { _uiState.value = _uiState.value.copy(showCreditNoteSheet = false, creditNoteReason = "", creditNoteNoticeDate = "") }
    fun onCreditNoteReasonChange(reason: String)     { _uiState.value = _uiState.value.copy(creditNoteReason = reason) }
    fun onCreditNoteNoticeDateChange(date: String)   { _uiState.value = _uiState.value.copy(creditNoteNoticeDate = date) }

    fun issueCreditNote() {
        val tx = _uiState.value.transaction ?: return
        val reason = _uiState.value.creditNoteReason
        val noticeDate = _uiState.value.creditNoteNoticeDate
        if (reason.isBlank()) { _uiState.value = _uiState.value.copy(errorMessage = "Please select a reason."); return }
        if (reason == "Personal Illness" && noticeDate.isBlank()) { _uiState.value = _uiState.value.copy(errorMessage = "Please select a notice date."); return }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isIssuingCreditNote = true)
            val username = sessionManager.getUsername() ?: ""
            val shiftId  = sessionManager.getShiftId()  ?: ""
            when (val result = creditNoteRepository.createCreditNote(
                CreateCreditNoteRequest(
                    txRef      = tx.ref,
                    client     = tx.customerName ?: "Walk-in",
                    reason     = reason,
                    noticeDate = noticeDate.ifBlank { null },
                    raisedBy   = username,
                    shiftId    = shiftId
                )
            )) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isIssuingCreditNote = false, showCreditNoteSheet = false,
                    creditNoteReason = "", creditNoteNoticeDate = "",
                    successMessage = "Credit note issued successfully!"
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isIssuingCreditNote = false, errorMessage = result.exception.message
                )
                else -> {}
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }

    fun reprintReceipt() {
        val txn = _uiState.value.transaction ?: return
        if (_uiState.value.isReceiptPrinted) return
        viewModelScope.launch(Dispatchers.IO) {
            printerManager.init()
            val formattedDate = try {
                java.time.LocalDate.parse(txn.txDate)
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"))
            } catch (_: Exception) { txn.txDate }
            val formattedTime = try {
                java.time.LocalTime.parse(txn.txTime)
                    .format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a")).lowercase()
            } catch (_: Exception) { txn.txTime }
            val subTotal  = txn.amount - txn.vatAmount
            val qrContent = txn.receipt?.fiscalQrUrl?.takeIf { it.isNotBlank() }
                ?: txn.receipt?.receiptNumber?.let { "https://fdms.zimra.co.zw/verify/$it" } ?: ""
            val receiptData = TransactionReceiptData(
                ref           = txn.ref,
                date          = formattedDate,
                time          = formattedTime,
                stationName   = txn.station.name,
                marshalName  = txn.marshalName ?: sessionManager.getFullName() ?: txn.marshalUsername ?: "",
                customerName  = txn.customerName,
                items         = txn.itemsList.map { item ->
                    ReceiptItem(
                        description = item.descr,
                        qty         = item.quantity,
                        unitPrice   = String.format("%.2f", item.unitPrice),
                        total       = String.format("%.2f", item.totalPrice)
                    )
                },
                subTotal      = String.format("%.2f", subTotal),
                vatRate       = String.format("%.1f", txn.vatRate),
                vatAmount     = String.format("%.2f", txn.vatAmount),
                shiftId       = txn.shiftId,
                total         = String.format("%.2f", txn.amount),
                qrContent     = qrContent,
                fiscalVerificationCode = txn.receipt?.fiscalVerificationCode ?: "",
                fiscalDeviceId         = txn.virtualDeviceId ?: "",
                fiscalDayNo            = txn.receipt?.fiscalDay?.takeIf { it.isNotBlank() } ?: "",
                fiscalOperationId      = txn.receipt?.fiscalOperationId ?: "",
                zimraInvoiceNo         = txn.receipt?.fiscalReceiptId?.toString() ?: "",
                isFiscalized           = txn.receipt?.fiscalStatus == "SUCCESS",
                fiscalFailedReason     = if (txn.receipt?.fiscalStatus == "FAILED") txn.receipt.fiscalError else null,
                payments      = txn.breakdown.map { b ->
                    ReceiptPayment(type = b.type, currency = b.originalCurrency, amount = String.format("%.2f", b.originalAmount))
                },
                tin      = _uiState.value.orgTin.ifBlank { BuildConfig.ORG_TIN },
                vatReg   = _uiState.value.orgVatReg.ifBlank { BuildConfig.ORG_VAT_REG }
            )
            appSettingsRepository.syncSettings()
            val result = if (appSettingsRepository.isDoubleReceiptPrint()) {
                val r1 = printerManager.printTransactionReceipt(receiptData, copyLabel = "** CUSTOMER COPY **")
                if (r1 is PrintResult.Success) printerManager.printTransactionReceipt(receiptData, copyLabel = "** MARSHAL COPY **") else r1
            } else {
                printerManager.printTransactionReceipt(receiptData)
            }
            if (result is PrintResult.Success) {
                devicePreferences.markReceiptPrinted(txn.ref)
                _uiState.value = _uiState.value.copy(isReceiptPrinted = true)
            }
        }
    }

    fun reprintEntryTickets() {
        val txn = _uiState.value.transaction ?: return
        viewModelScope.launch(Dispatchers.IO) {
            printerManager.init()
            val entryTickets = _uiState.value.entryTickets
            var lastResult: PrintResult = PrintResult.NotAvailable
            val usedRefs = mutableSetOf<Int>()
            fun uniqueFourDigitRef(): String {
                var n: Int
                do { n = (1000..9999).random() } while (!usedRefs.add(n))
                return n.toString()
            }
            entryTickets.forEachIndexed { index, entry ->
                val formattedDate = try {
                    val dt = java.time.LocalDateTime.parse(
                        entry.createdAt.take(19),
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
                    )
                    dt.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy hh:mm a"))
                } catch (_: Exception) { entry.createdAt }
                val ticketData = EntryTicketData(
                    ticketNo     = txn.ref,
                    parkName     = "Zimbabwe National Parks",
                    date         = formattedDate,
                    entryType    = entry.productDescr,
                    vehiclePlate = null,
                    txRef        = uniqueFourDigitRef(),
                    receiptNo    = txn.receipt?.receiptNumber ?: "",
                    qrContent    = txn.receipt?.fiscalQrUrl?.takeIf { it.isNotBlank() }
                        ?: txn.receipt?.receiptNumber?.let { "https://fdms.zimra.co.zw/verify/$it" } ?: ""
                )
                lastResult = printerManager.printEntryTicket(ticketData)
                if (index < entryTickets.size - 1) delay(200)
            }
            val printedOk = lastResult is PrintResult.Success
            if (printedOk) devicePreferences.markEntryTicketsPrinted(txn.ref)
            _uiState.value = _uiState.value.copy(
                isTicketsPrinted = printedOk,
                successMessage = when {
                    printedOk -> "Entry tickets printed ✓"
                    lastResult is PrintResult.NotAvailable -> "Printer offline — connect printer and try again"
                    lastResult is PrintResult.NoPaper      -> "Out of paper — reload and try again"
                    else -> "Print failed — try again"
                }
            )
        }
    }

    fun forceReprintEntryTickets() {
        _uiState.value = _uiState.value.copy(isTicketsPrinted = false)
        reprintEntryTickets()
    }
}