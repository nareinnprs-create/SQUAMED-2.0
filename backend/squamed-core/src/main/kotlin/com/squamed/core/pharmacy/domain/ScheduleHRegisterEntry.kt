package com.squamed.core.pharmacy.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** Schedule H / H1 / X / NDPS OPD sale register row. */
@Entity
@Table(name = "schedule_h_register", schema = "pharmacy")
class ScheduleHRegisterEntry(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "sale_id", nullable = false)
  var saleId: UUID,
  @Column(name = "sale_line_id")
  var saleLineId: UUID? = null,
  @Column(name = "drug_id")
  var drugId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "schedule", nullable = false, length = 10)
  var schedule: String,
  @Column(name = "quantity", nullable = false)
  var quantity: Int,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "patient_name", length = 200)
  var patientName: String? = null,
  @Column(name = "prescription_number", length = 80)
  var prescriptionNumber: String? = null,
  @Column(name = "prescriber_name", length = 200)
  var prescriberName: String? = null,
  @Column(name = "prescriber_reg_no", length = 80)
  var prescriberRegNo: String? = null,
  @Column(name = "dispensed_by")
  var dispensedBy: UUID? = null,
  @Column(name = "second_authorizer_id")
  var secondAuthorizerId: UUID? = null,
  @Column(name = "dispensed_at", nullable = false)
  var dispensedAt: Instant = Instant.now(),
) : BaseEntity()
