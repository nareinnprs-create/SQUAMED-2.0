package com.squamed.core.staffexp.repository

import com.squamed.core.staffexp.domain.StaffExpGuidedTour
import com.squamed.core.staffexp.domain.StaffExpHelpArticle
import com.squamed.core.staffexp.domain.StaffExpNotificationPref
import com.squamed.core.staffexp.domain.StaffExpReleaseNote
import com.squamed.core.staffexp.domain.StaffExpRoleCockpit
import com.squamed.core.staffexp.domain.StaffExpSavedView
import com.squamed.core.staffexp.domain.StaffExpShiftHandover
import com.squamed.core.staffexp.domain.StaffExpSuperUserCert
import com.squamed.core.staffexp.domain.StaffExpSupportTicket
import com.squamed.core.staffexp.domain.StaffExpTrainingAssignment
import com.squamed.core.staffexp.domain.StaffExpTrainingCourse
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface StaffExpRoleCockpitRepository : JpaRepository<StaffExpRoleCockpit, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpRoleCockpit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpRoleCockpit?
}

interface StaffExpTrainingCourseRepository : JpaRepository<StaffExpTrainingCourse, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpTrainingCourse>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpTrainingCourse?
}

interface StaffExpTrainingAssignmentRepository : JpaRepository<StaffExpTrainingAssignment, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpTrainingAssignment>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpTrainingAssignment?
}

interface StaffExpSuperUserCertRepository : JpaRepository<StaffExpSuperUserCert, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpSuperUserCert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpSuperUserCert?
}

interface StaffExpSupportTicketRepository : JpaRepository<StaffExpSupportTicket, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpSupportTicket>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpSupportTicket?
}

interface StaffExpSavedViewRepository : JpaRepository<StaffExpSavedView, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpSavedView>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpSavedView?
}

interface StaffExpHelpArticleRepository : JpaRepository<StaffExpHelpArticle, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpHelpArticle>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpHelpArticle?
}

interface StaffExpGuidedTourRepository : JpaRepository<StaffExpGuidedTour, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpGuidedTour>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpGuidedTour?
}

interface StaffExpNotificationPrefRepository : JpaRepository<StaffExpNotificationPref, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpNotificationPref>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpNotificationPref?
}

interface StaffExpReleaseNoteRepository : JpaRepository<StaffExpReleaseNote, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpReleaseNote>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpReleaseNote?
}

interface StaffExpShiftHandoverRepository : JpaRepository<StaffExpShiftHandover, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<StaffExpShiftHandover>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): StaffExpShiftHandover?
}
