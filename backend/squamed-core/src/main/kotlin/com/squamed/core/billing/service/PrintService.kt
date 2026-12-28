package com.squamed.core.billing.service

import com.squamed.core.billing.domain.Invoice
import com.squamed.core.billing.domain.Payment
import com.squamed.core.billing.repository.CreditNoteRepository
import com.squamed.core.billing.repository.HospitalTaxProfileRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.repository.TaxLineRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class PrintService(
  private val invoiceRepository: InvoiceRepository,
  private val invoiceLineRepository: InvoiceLineRepository,
  private val paymentRepository: PaymentRepository,
  private val taxLineRepository: TaxLineRepository,
  private val creditNoteRepository: CreditNoteRepository,
  private val taxProfileRepository: HospitalTaxProfileRepository,
  private val hospitalRepository: HospitalRepository,
  private val patientRepository: PatientRecordRepository,
  private val creditService: CreditService,
) {
  private val dtFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZoneId.systemDefault())

  private fun esc(value: Any?): String =
    (value?.toString() ?: "")
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&#39;")

  private fun money(value: BigDecimal?): String = (value ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString()

  private fun page(
    title: String,
    body: String,
    thermal: Boolean,
  ): String =
    "<!doctype html><html><head><meta charset=\"utf-8\"><title>${esc(title)}</title><style>" +
      (
        if (thermal) {
          "@page{size:80mm auto;margin:3mm}body{font-family:'Courier New',monospace;font-size:11px;width:74mm;margin:0}" +
            "table{width:100%;border-collapse:collapse}td,th{padding:1px 0;text-align:left;font-size:10px}" +
            ".right{text-align:right}.center{text-align:center}.line{border-top:1px dashed #000;margin:4px 0}"
        } else {
          "@page{size:A4;margin:14mm}body{font-family:Arial,sans-serif;font-size:12px;color:#111}" +
            "table{width:100%;border-collapse:collapse;margin-top:8px}td,th{border-bottom:1px solid #ddd;padding:5px;text-align:left}" +
            ".right{text-align:right}.center{text-align:center}.line{border-top:1px solid #333;margin:10px 0}" +
            "h1{font-size:18px;margin:0}h2{font-size:14px;margin:8px 0}"
        }
      ) +
      "</style></head><body>$body</body></html>"

  private fun hospitalHeader(hospitalId: UUID): Map<String, Any?> {
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    val profile = taxProfileRepository.findByHospitalId(hospitalId)
    return mapOf(
      "name" to (hospital?.legalName ?: hospital?.name ?: "Hospital"),
      "address" to listOfNotNull(hospital?.addressLine1, hospital?.city, hospital?.postalCode).joinToString(", "),
      "phone" to hospital?.phone,
      "email" to hospital?.email,
      "gstin" to profile?.gstin,
      "stateCode" to profile?.stateCode,
    )
  }

  private fun patientInfo(patientId: UUID): Map<String, Any?> {
    val patient = patientRepository.findById(patientId).orElse(null)
    return mapOf(
      "id" to patientId,
      "name" to (patient?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ") } ?: "Patient"),
      "mrn" to patient?.mrn,
      "phone" to patient?.phone,
      "address" to patient?.let { listOfNotNull(it.addressLine1, it.city, it.postalCode).joinToString(", ") },
      "gstin" to patient?.let { p -> p.idNumber?.takeIf { p.idType.equals("GSTIN", ignoreCase = true) } },
    )
  }

  @Transactional(readOnly = true)
  fun invoicePrint(
    hospitalId: UUID,
    invoiceId: UUID,
    format: String?,
  ): Map<String, Any?> {
    val invoice = invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    if (invoice.hospitalId != hospitalId) throw IllegalArgumentException("INVOICE_NOT_FOUND")
    val lines = invoiceLineRepository.findByInvoiceId(invoiceId)
    val payments = paymentRepository.findByInvoiceId(invoiceId)
    val taxLines = taxLineRepository.findByInvoiceId(invoiceId)
    val creditNotes = creditNoteRepository.findByInvoiceId(invoiceId)
    val hospital = hospitalHeader(hospitalId)
    val patient = patientInfo(invoice.patientId)
    val thermal = format?.trim()?.lowercase() == "thermal"
    val amountInWords = AmountInWords.rupees(invoice.totalInr)
    val placeOfSupply = hospital["stateCode"]?.toString()?.takeIf { it.isNotBlank() }
    val patientAddress = patient["address"]?.toString()?.takeIf { it.isNotBlank() }
    val buyerGstin = patient["gstin"]?.toString()?.takeIf { it.isNotBlank() }
    val cgstTotal = invoice.taxInr.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
    val sgstTotal = invoice.taxInr.subtract(cgstTotal)
    val lineRows =
      lines.joinToString("") { line ->
        "<tr><td>${esc(
          line.description,
        )}</td><td>${esc(line.hsnCode ?: "-")}</td><td class=\"right\">${line.quantity}</td><td class=\"right\">${money(
          line.unitPriceInr,
        )}</td><td class=\"right\">${money(line.totalInr)}</td></tr>"
      }
    val paymentRows =
      payments.joinToString("") { p ->
        "<tr><td>${esc(p.method)}</td><td>${esc(p.reference ?: "-")}</td><td class=\"right\">${money(p.amountInr)}</td></tr>"
      }
    val html =
      page(
        "Invoice ${invoice.invoiceNumber}",
        "<div class=\"center\"><h1>${esc(hospital["name"])}</h1><div>${esc(hospital["address"])}</div>" +
          "<div>${esc(hospital["phone"] ?: "")} ${esc(hospital["email"] ?: "")}</div>" +
          (hospital["gstin"]?.let { "<div>GSTIN: ${esc(it)}</div>" } ?: "") +
          "</div><div class=\"line\"></div>" +
          "<h2>${if (invoice.invoiceType == "IP") "Final Bill" else "Invoice"} ${esc(invoice.invoiceNumber)}</h2>" +
          "<div>Patient: <b>${esc(patient["name"])}</b> (MRN ${esc(patient["mrn"] ?: "-")})</div>" +
          (buyerGstin?.let { "<div>Buyer GSTIN: ${esc(it)}</div>" } ?: "") +
          (patientAddress?.let { "<div>Buyer Address: ${esc(it)}</div>" } ?: "") +
          (placeOfSupply?.let { "<div>Place of Supply: ${esc(it)}</div>" } ?: "") +
          "<div>Date: ${esc(dtFormatter.format(invoice.issuedAt))} | Status: ${esc(invoice.status)} | Payer: ${esc(invoice.payerClass)}</div>" +
          "<table><thead><tr><th>Item</th><th>HSN/SAC</th><th class=\"right\">Qty</th><th class=\"right\">Rate</th>" +
          "<th class=\"right\">Amount</th></tr></thead><tbody>$lineRows</tbody></table>" +
          "<div class=\"line\"></div>" +
          "<table><tbody>" +
          "<tr><td>Subtotal</td><td class=\"right\">${money(invoice.subtotalInr)}</td></tr>" +
          "<tr><td>Discount${invoice.discountReason?.let { " (${esc(it)})" } ?: ""}</td><td class=\"right\">${money(invoice.discountInr)}</td></tr>" +
          "<tr><td>CGST</td><td class=\"right\">${money(cgstTotal)}</td></tr>" +
          "<tr><td>SGST</td><td class=\"right\">${money(sgstTotal)}</td></tr>" +
          "<tr><td>Tax (GST)</td><td class=\"right\">${money(invoice.taxInr)}</td></tr>" +
          "<tr><td><b>Total</b></td><td class=\"right\"><b>${money(invoice.totalInr)}</b></td></tr>" +
          "<tr><td>Amount in words</td><td class=\"right\">${esc(amountInWords)}</td></tr>" +
          "<tr><td>Paid</td><td class=\"right\">${money(invoice.amountPaidInr)}</td></tr>" +
          "<tr><td><b>Balance due</b></td><td class=\"right\"><b>${money(invoice.amountDueInr)}</b></td></tr>" +
          "</tbody></table>" +
          (
            if (paymentRows.isNotEmpty()) {
              "<h2>Payments</h2><table><thead><tr><th>Method</th><th>Reference</th>" +
                "<th class=\"right\">Amount</th></tr></thead><tbody>$paymentRows</tbody></table>"
            } else {
              ""
            }
          ) +
          (
            if (taxLines.isNotEmpty()) {
              "<h2>Tax summary</h2><table><thead><tr><th>HSN/SAC</th><th>Category</th>" +
                "<th class=\"right\">Taxable</th><th class=\"right\">Rate %</th><th class=\"right\">CGST</th>" +
                "<th class=\"right\">SGST</th><th class=\"right\">Tax</th></tr></thead><tbody>" +
                taxLines.joinToString("") { t ->
                  val cgst = t.taxInr.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
                  val sgst = t.taxInr.subtract(cgst)
                  "<tr><td>${esc(
                    t.hsnCode ?: "-",
                  )}</td><td>${esc(
                    t.taxCategory,
                  )}</td><td class=\"right\">${money(t.taxableInr)}</td><td class=\"right\">${t.ratePct}</td>" +
                    "<td class=\"right\">${money(cgst)}</td><td class=\"right\">${money(sgst)}</td>" +
                    "<td class=\"right\">${money(t.taxInr)}</td></tr>"
                } + "</tbody></table>"
            } else {
              ""
            }
          ) +
          (
            if (creditNotes.isNotEmpty()) {
              "<h2>Credit notes</h2><table><thead><tr><th>Note</th><th>Reason</th><th class=\"right\">Amount</th></tr></thead><tbody>" +
                creditNotes.joinToString("") { c ->
                  "<tr><td>${esc(c.noteNumber)}</td><td>${esc(c.reason)}</td><td class=\"right\">${money(c.amountInr)}</td></tr>"
                } + "</tbody></table>"
            } else {
              ""
            }
          ) +
          "<div class=\"line\"></div><div class=\"center\">Computer-generated ${if (thermal) "thermal receipt" else "final bill"}. Thank you.</div>",
        thermal,
      )
    val thermalText =
      buildString {
        appendLine("${hospital["name"]}")
        if (!hospital["address"].toString().isBlank()) appendLine(hospital["address"])
        if (hospital["gstin"] != null) appendLine("GSTIN: ${hospital["gstin"]}")
        appendLine("-".repeat(32))
        appendLine("${if (invoice.invoiceType == "IP") "FINAL BILL" else "INVOICE"} ${invoice.invoiceNumber}")
        appendLine("Patient: ${patient["name"]} (${patient["mrn"] ?: "-"})")
        appendLine("Date: ${dtFormatter.format(invoice.issuedAt)}")
        appendLine("-".repeat(32))
        lines.forEach { line ->
          appendLine("${line.description.take(22)}")
          appendLine("  ${line.quantity} x ${money(line.unitPriceInr)} = ${money(line.totalInr)}")
        }
        appendLine("-".repeat(32))
        appendLine("Subtotal: ${money(invoice.subtotalInr)}")
        appendLine("Discount: ${money(invoice.discountInr)}")
        appendLine("CGST: ${money(cgstTotal)}")
        appendLine("SGST: ${money(sgstTotal)}")
        appendLine("Tax: ${money(invoice.taxInr)}")
        appendLine("TOTAL: ${money(invoice.totalInr)}")
        appendLine("In words: $amountInWords")
        appendLine("Paid: ${money(invoice.amountPaidInr)}")
        appendLine("Due: ${money(invoice.amountDueInr)}")
        appendLine("-".repeat(32))
        appendLine("Thank you. Get well soon!")
      }
    return mapOf(
      "format" to if (thermal) "thermal" else "a4",
      "hospital" to hospital,
      "patient" to patient,
      "invoice" to
        mapOf(
          "id" to invoice.id,
          "invoiceNumber" to invoice.invoiceNumber,
          "invoiceType" to invoice.invoiceType,
          "status" to invoice.status,
          "issuedAt" to invoice.issuedAt,
          "subtotalInr" to invoice.subtotalInr,
          "discountInr" to invoice.discountInr,
          "discountReason" to invoice.discountReason,
          "taxInr" to invoice.taxInr,
          "cgstInr" to cgstTotal,
          "sgstInr" to sgstTotal,
          "totalInr" to invoice.totalInr,
          "amountInWords" to amountInWords,
          "placeOfSupply" to placeOfSupply,
          "amountPaidInr" to invoice.amountPaidInr,
          "amountDueInr" to invoice.amountDueInr,
          "payerClass" to invoice.payerClass,
        ),
      "lines" to
        lines.map {
          mapOf(
            "description" to it.description,
            "quantity" to it.quantity,
            "unitPriceInr" to it.unitPriceInr,
            "totalInr" to it.totalInr,
            "hsnCode" to it.hsnCode,
          )
        },
      "payments" to
        payments.map {
          mapOf(
            "id" to it.id,
            "method" to it.method,
            "amountInr" to it.amountInr,
            "reference" to it.reference,
            "receivedAt" to it.receivedAt,
            "counterCode" to it.counterCode,
          )
        },
      "taxLines" to
        taxLines.map {
          val cgst = it.taxInr.divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
          mapOf(
            "hsnCode" to it.hsnCode,
            "taxCategory" to it.taxCategory,
            "taxableInr" to it.taxableInr,
            "ratePct" to it.ratePct,
            "cgstInr" to cgst,
            "sgstInr" to it.taxInr.subtract(cgst),
            "taxInr" to it.taxInr,
          )
        },
      "creditNotes" to creditNotes.map { mapOf("noteNumber" to it.noteNumber, "amountInr" to it.amountInr, "reason" to it.reason) },
      "html" to html,
      "thermalText" to thermalText,
    )
  }

  @Transactional(readOnly = true)
  fun paymentReceipt(
    hospitalId: UUID,
    paymentId: UUID,
    format: String?,
  ): Map<String, Any?> {
    val payment = paymentRepository.findById(paymentId).orElseThrow { IllegalArgumentException("PAYMENT_NOT_FOUND") }
    val invoice = invoiceRepository.findById(payment.invoiceId).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
    if (invoice.hospitalId != hospitalId) throw IllegalArgumentException("PAYMENT_NOT_FOUND")
    val hospital = hospitalHeader(hospitalId)
    val patient = patientInfo(payment.patientId)
    val thermal = format?.trim()?.lowercase() != "a4"
    val receiptNo = "RCPT-${payment.id.toString().take(8).uppercase()}"
    val html =
      page(
        "Payment receipt $receiptNo",
        "<div class=\"center\"><h1>${esc(hospital["name"])}</h1><div>${esc(hospital["address"])}</div>" +
          (hospital["gstin"]?.let { "<div>GSTIN: ${esc(it)}</div>" } ?: "") + "</div><div class=\"line\"></div>" +
          "<h2>Payment Receipt $receiptNo</h2>" +
          "<div>Patient: <b>${esc(patient["name"])}</b> (MRN ${esc(patient["mrn"] ?: "-")})</div>" +
          "<div>Invoice: ${esc(invoice.invoiceNumber)} | Date: ${esc(dtFormatter.format(payment.receivedAt))}</div>" +
          "<table><tbody>" +
          "<tr><td>Amount received</td><td class=\"right\"><b>${money(payment.amountInr)}</b></td></tr>" +
          "<tr><td>Method</td><td class=\"right\">${esc(payment.method.uppercase())}</td></tr>" +
          "<tr><td>Reference</td><td class=\"right\">${esc(payment.reference ?: "-")}</td></tr>" +
          "<tr><td>Counter</td><td class=\"right\">${esc(payment.counterName ?: payment.counterCode ?: "-")}</td></tr>" +
          "<tr><td>Invoice total</td><td class=\"right\">${money(invoice.totalInr)}</td></tr>" +
          "<tr><td>Paid to date</td><td class=\"right\">${money(invoice.amountPaidInr)}</td></tr>" +
          "<tr><td>Balance due</td><td class=\"right\">${money(invoice.amountDueInr)}</td></tr>" +
          "</tbody></table><div class=\"line\"></div><div class=\"center\">Thank you.</div>",
        thermal,
      )
    val thermalText =
      buildString {
        appendLine(hospital["name"])
        if (!hospital["address"].toString().isBlank()) appendLine(hospital["address"])
        appendLine("-".repeat(32))
        appendLine("PAYMENT RECEIPT")
        appendLine("Receipt: $receiptNo")
        appendLine("Patient: ${patient["name"]} (${patient["mrn"] ?: "-"})")
        appendLine("Invoice: ${invoice.invoiceNumber}")
        appendLine("Date: ${dtFormatter.format(payment.receivedAt)}")
        appendLine("-".repeat(32))
        appendLine("Amount: ${money(payment.amountInr)}")
        appendLine("Method: ${payment.method.uppercase()}")
        appendLine("Ref: ${payment.reference ?: "-"}")
        appendLine("Counter: ${payment.counterName ?: payment.counterCode ?: "-"}")
        appendLine("-".repeat(32))
        appendLine("Balance due: ${money(invoice.amountDueInr)}")
        appendLine("Thank you.")
      }
    return mapOf(
      "format" to if (thermal) "thermal" else "a4",
      "receiptNumber" to receiptNo,
      "hospital" to hospital,
      "patient" to patient,
      "payment" to
        mapOf(
          "id" to payment.id,
          "invoiceId" to payment.invoiceId,
          "amountInr" to payment.amountInr,
          "method" to payment.method,
          "reference" to payment.reference,
          "status" to payment.status,
          "receivedBy" to payment.receivedBy,
          "receivedAt" to payment.receivedAt,
          "counterCode" to payment.counterCode,
          "counterName" to payment.counterName,
        ),
      "invoice" to
        mapOf(
          "id" to invoice.id,
          "invoiceNumber" to invoice.invoiceNumber,
          "totalInr" to invoice.totalInr,
          "amountPaidInr" to invoice.amountPaidInr,
          "amountDueInr" to invoice.amountDueInr,
        ),
      "html" to html,
      "thermalText" to thermalText,
    )
  }

  @Transactional(readOnly = true)
  fun patientStatement(
    hospitalId: UUID,
    patientId: UUID,
    from: Instant?,
    to: Instant?,
    format: String?,
  ): Map<String, Any?> {
    val ledger = creditService.statementRows(hospitalId, patientId, from, to)
    val hospital = hospitalHeader(hospitalId)
    val thermal = format?.trim()?.lowercase() == "thermal"
    val entryRows =
      ledger.entries.joinToString("") { entry ->
        val date = entry.occurredAt?.let { dtFormatter.format(it).take(10) } ?: "-"
        "<tr><td>$date</td><td>${esc(
          entry.description,
        )}</td><td class=\"right\">${if (entry.entryType == "DEBIT") {
          money(
            entry.amountInr,
          )
        } else {
          ""
        }}</td><td class=\"right\">${if (entry.entryType == "CREDIT") {
          money(
            entry.amountInr,
          )
        } else {
          ""
        }}</td><td class=\"right\">${money(entry.runningBalanceInr)}</td></tr>"
      }
    val html =
      page(
        "Patient statement",
        "<div class=\"center\"><h1>${esc(hospital["name"])}</h1><div>${esc(hospital["address"])}</div></div><div class=\"line\"></div>" +
          "<h2>Patient Credit Statement</h2>" +
          "<div>Patient: <b>${esc(ledger.patientName ?: "Patient")}</b> (MRN ${esc(ledger.mrn ?: "-")})</div>" +
          "<div>Generated: ${esc(dtFormatter.format(Instant.now()))}</div>" +
          "<table><thead><tr><th>Date</th><th>Particulars</th><th class=\"right\">Debit</th>" +
          "<th class=\"right\">Credit</th><th class=\"right\">Balance</th></tr></thead><tbody>$entryRows</tbody></table>" +
          "<div class=\"line\"></div><table><tbody>" +
          "<tr><td>Total debited</td><td class=\"right\">${money(ledger.totalDebitedInr)}</td></tr>" +
          "<tr><td>Total credited</td><td class=\"right\">${money(ledger.totalCreditedInr)}</td></tr>" +
          "<tr><td><b>Outstanding</b></td><td class=\"right\"><b>${money(ledger.outstandingInr)}</b></td></tr>" +
          "<tr><td>Advance/credit balance</td><td class=\"right\">${money(ledger.advanceInr)}</td></tr>" +
          "</tbody></table>",
        thermal,
      )
    val thermalText =
      buildString {
        appendLine(hospital["name"])
        appendLine("-".repeat(32))
        appendLine("PATIENT STATEMENT")
        appendLine("${ledger.patientName ?: "Patient"} (${ledger.mrn ?: "-"})")
        appendLine("-".repeat(32))
        ledger.entries.forEach { entry ->
          appendLine("${entry.occurredAt?.let { dtFormatter.format(it).take(10) } ?: "-"} ${entry.entryType.take(1)} ${money(entry.amountInr)}")
          appendLine("  ${entry.description.take(30)}")
        }
        appendLine("-".repeat(32))
        appendLine("Outstanding: ${money(ledger.outstandingInr)}")
        appendLine("Advance: ${money(ledger.advanceInr)}")
      }
    return mapOf(
      "format" to if (thermal) "thermal" else "a4",
      "hospital" to hospital,
      "ledger" to ledger,
      "html" to html,
      "thermalText" to thermalText,
    )
  }
}
