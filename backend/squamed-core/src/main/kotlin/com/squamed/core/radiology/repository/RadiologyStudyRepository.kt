package com.squamed.core.radiology.repository

import com.squamed.core.radiology.domain.RadiologyStudy
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RadiologyStudyRepository : JpaRepository<RadiologyStudy, UUID> {
  fun findByOrderId(orderId: UUID): RadiologyStudy?

  // 08.07: a DICOM StudyInstanceUID is globally unique. Finding it is how a connector that holds only
  // the UID reaches the order it belongs to.
  fun findByStudyInstanceUid(studyInstanceUid: String): RadiologyStudy?
}
