package com.squamed.core.terminology.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.AttributeOverride
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "code_system", schema = "terminology")
@AttributeOverride(name = "version", column = Column(name = "lock_version", nullable = false))
class TermCodeSystem(
  hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 64)
  var code: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "version", length = 40)
  var codeVersion: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "concept_map", schema = "terminology")
class TermConceptMap(
  hospitalId: UUID,
  @Column(name = "source_system", nullable = false, length = 64)
  var sourceSystem: String,
  @Column(name = "source_code", nullable = false, length = 64)
  var sourceCode: String,
  @Column(name = "target_system", nullable = false, length = 64)
  var targetSystem: String,
  @Column(name = "target_code", nullable = false, length = 64)
  var targetCode: String,
  @Column(name = "equivalence", nullable = false, length = 32)
  var equivalence: String = "EQUIVALENT",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "fhir_resource_record", schema = "terminology")
class TermFhirResourceRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "resource_type", nullable = false, length = 40)
  var resourceType: String,
  @Column(name = "resource_id", nullable = false, length = 120)
  var resourceId: String,
  @Column(name = "fhir_version", nullable = false, length = 10)
  var fhirVersion: String = "R4",
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "VALID",
  @Column(name = "validated_at")
  var validatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "hl7_message_log", schema = "terminology")
class TermHl7MessageLog(
  hospitalId: UUID,
  @Column(name = "message_type", nullable = false, length = 20)
  var messageType: String,
  @Column(name = "direction", nullable = false, length = 12)
  var direction: String,
  @Column(name = "message_control_id", nullable = false, length = 120)
  var messageControlId: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "processed_at")
  var processedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dicom_study", schema = "terminology")
class TermDicomStudy(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "study_uid", nullable = false, length = 128)
  var studyUid: String,
  @Column(name = "modality", length = 20)
  var modality: String? = null,
  @Column(name = "accession_no", length = 64)
  var accessionNo: String? = null,
  @Column(name = "pacs_url", length = 400)
  var pacsUrl: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REGISTERED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ihe_document", schema = "terminology")
class TermIheDocument(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "document_type", nullable = false, length = 60)
  var documentType: String,
  @Column(name = "document_uid", nullable = false, length = 128)
  var documentUid: String,
  @Column(name = "repository_url", length = 400)
  var repositoryUrl: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUBMITTED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "namaste_mapping", schema = "terminology")
class TermNamasteMapping(
  hospitalId: UUID,
  @Column(name = "diagnosis_code", nullable = false, length = 64)
  var diagnosisCode: String,
  @Column(name = "namaste_code", nullable = false, length = 64)
  var namasteCode: String,
  @Column(name = "description", length = 300)
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
