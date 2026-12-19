package com.squamed.core.pharmacy.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** Store requisition: requested → received (adds stock via ledger) or cancelled. */
@Entity
@Table(name = "indent", schema = "pharmacy")
class Indent(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "drug_id")
  var drugId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "quantity_requested", nullable = false)
  var quantityRequested: Int,
  @Column(name = "quantity_received", nullable = false)
  var quantityReceived: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "requested",
  @Column(name = "note", length = 400)
  var note: String? = null,
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "received_at")
  var receivedAt: Instant? = null,
  @Column(name = "ward", length = 100)
  var ward: String? = null,
  @Column(name = "quantity_issued", nullable = false)
  var quantityIssued: Int = 0,
  @Column(name = "quantity_returned", nullable = false)
  var quantityReturned: Int = 0,
  @Column(name = "issued_by")
  var issuedBy: UUID? = null,
  @Column(name = "issued_at")
  var issuedAt: Instant? = null,
  @Column(name = "returned_at")
  var returnedAt: Instant? = null,
  @Column(name = "bin_code", length = 60)
  var binCode: String? = null,
  @Column(name = "stock_id")
  var stockId: UUID? = null,
) : BaseEntity()
