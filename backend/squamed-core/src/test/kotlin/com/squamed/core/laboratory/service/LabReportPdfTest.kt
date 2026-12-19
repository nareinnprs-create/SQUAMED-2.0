package com.squamed.core.laboratory.service

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LabReportPdfTest {
  private fun render(language: String): String =
    String(
      LabReportPdf.render(
        hospitalName = "Squamed Hospital",
        orderNumber = "LO-2026-0001",
        reportVersion = 1,
        patientLines = listOf("Patient: Test"),
        rows = listOf(LabReportRow("Haemoglobin", "13.5", "g/dL", "13-17", "")),
        amendmentLines = emptyList(),
        footer = "footer",
        language = language,
      ),
      Charsets.US_ASCII,
    )

  @Test
  fun `local language labels render in the report pdf`() {
    assertTrue(render("en").contains("LABORATORY REPORT"))
    assertTrue(render("hi").contains("PARINAM"))
    assertTrue(render("ta").contains("MUDIVU"))
  }
}
