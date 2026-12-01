package com.squamed.core.hospitalconfig.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

// 01.10: a small binary the hospital owns - today only its logo. Stored beside the hospital so tenancy
// and deletion follow it, rather than in an object store keyed by a path someone has to keep honest.
@Entity
@Table(name = "hospital_asset", schema = "hospital_config")
class HospitalAsset(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "kind", nullable = false, length = 30)
  var kind: String,
  @Column(name = "content_type", nullable = false, length = 60)
  var contentType: String,
  @Column(name = "size_bytes", nullable = false)
  var sizeBytes: Int,
  @Column(name = "checksum", nullable = false, length = 64)
  var checksum: String,
  @Column(name = "bytes", nullable = false, columnDefinition = "BYTEA")
  var bytes: ByteArray,
) : BaseEntity() {
  override fun equals(other: Any?): Boolean = this === other || (other is HospitalAsset && other.id != null && other.id == id)

  override fun hashCode(): Int = id?.hashCode() ?: System.identityHashCode(this)
}
