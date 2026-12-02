package com.squamed.core.common.numbering

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.Table
import java.io.Serializable
import java.util.UUID

data class DocumentCounterId(
  val hospitalId: UUID = UUID(0, 0),
  val kind: String = "",
) : Serializable

@Entity
@Table(name = "document_counter", schema = "platform")
@IdClass(DocumentCounterId::class)
class DocumentCounter(
  @Id
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Id
  @Column(name = "kind", nullable = false, length = 40)
  var kind: String,
  @Column(name = "value", nullable = false)
  var value: Long,
)
