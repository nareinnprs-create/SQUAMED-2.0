package com.squamed.core.statutory.service

import com.squamed.core.patient.domain.PatientRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Shared government-form rendering helpers for statutory registers and evidence packs. */
object StatutoryFormats {
  private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.of("Asia/Kolkata"))
  private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

  fun formatInstant(value: Instant?): String = value?.let { dateTimeFormatter.format(it) } ?: ""

  fun formatDate(value: LocalDate?): String = value?.let { dateFormatter.format(it) } ?: ""

  fun patientName(patient: PatientRecord?): String =
    patient?.let {
      listOf(it.title, it.firstName, it.middleName, it.lastName)
        .filterNotNull()
        .filter { part -> part.isNotBlank() }
        .joinToString(" ")
    } ?: ""

  fun htmlDocument(
    title: String,
    body: String,
    lang: String = "en",
  ): String =
    """
    <!doctype html>
    <html lang="${escape(lang)}">
    <head>
      <meta charset="utf-8" />
      <title>${escape(title)}</title>
      <style>
        body { font-family: Georgia, 'Times New Roman', serif; color: #111; margin: 32px; }
        h1 { font-size: 20px; margin: 0 0 4px; }
        h2 { font-size: 16px; margin: 18px 0 6px; }
        .muted { color: #555; margin: 0 0 18px; }
        table { width: 100%; border-collapse: collapse; margin: 16px 0; }
        th, td { border: 1px solid #999; padding: 8px 10px; text-align: left; vertical-align: top; font-size: 14px; }
        th { width: 32%; background: #f5f5f5; font-weight: 600; }
        .sign { margin-top: 48px; display: flex; justify-content: space-between; gap: 24px; }
        .note { font-size: 12px; color: #444; margin: 12px 0; }
        @media print { body { margin: 12mm; } }
      </style>
    </head>
    <body>
      $body
      <script>window.onload = function () { window.print(); };</script>
    </body>
    </html>
    """.trimIndent()

  fun escape(value: String?): String =
    (value ?: "")
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")

  fun csv(
    headers: List<String>,
    rows: List<List<String?>>,
  ): String =
    buildString {
      appendLine(headers.joinToString(",") { csvCell(it) })
      rows.forEach { row -> appendLine(row.joinToString(",") { csvCell(it) }) }
    }

  fun csvCell(value: String?): String {
    val text = value ?: ""
    return if (text.contains(',') || text.contains('"') || text.contains('\n') || text.contains('\r')) {
      "\"" + text.replace("\"", "\"\"") + "\""
    } else {
      text
    }
  }
}
