package com.squamed.core.patientmobile.repository

import com.squamed.core.patientmobile.domain.PatientMobileBiometricLogin
import com.squamed.core.patientmobile.domain.PatientMobileConsentCapture
import com.squamed.core.patientmobile.domain.PatientMobileDeepLink
import com.squamed.core.patientmobile.domain.PatientMobileLanguagePref
import com.squamed.core.patientmobile.domain.PatientMobileNotification
import com.squamed.core.patientmobile.domain.PatientMobileOfflineRecord
import com.squamed.core.patientmobile.domain.PatientMobilePushToken
import com.squamed.core.patientmobile.domain.PatientMobileSession
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PatientMobileSessionRepository : JpaRepository<PatientMobileSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobileSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobileSession?
}

interface PatientMobilePushTokenRepository : JpaRepository<PatientMobilePushToken, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobilePushToken>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobilePushToken?
}

interface PatientMobileBiometricLoginRepository : JpaRepository<PatientMobileBiometricLogin, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobileBiometricLogin>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobileBiometricLogin?
}

interface PatientMobileDeepLinkRepository : JpaRepository<PatientMobileDeepLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobileDeepLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobileDeepLink?
}

interface PatientMobileConsentCaptureRepository : JpaRepository<PatientMobileConsentCapture, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobileConsentCapture>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobileConsentCapture?
}

interface PatientMobileOfflineRecordRepository : JpaRepository<PatientMobileOfflineRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobileOfflineRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobileOfflineRecord?
}

interface PatientMobileNotificationRepository : JpaRepository<PatientMobileNotification, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobileNotification>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobileNotification?
}

interface PatientMobileLanguagePrefRepository : JpaRepository<PatientMobileLanguagePref, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatientMobileLanguagePref>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatientMobileLanguagePref?
}
