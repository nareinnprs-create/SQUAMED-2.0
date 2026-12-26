package com.squamed.core.mobileux.repository

import com.squamed.core.mobileux.domain.MobileUxAccessibilityAudit
import com.squamed.core.mobileux.domain.MobileUxDeepLink
import com.squamed.core.mobileux.domain.MobileUxLocalePack
import com.squamed.core.mobileux.domain.MobileUxLowLiteracyContent
import com.squamed.core.mobileux.domain.MobileUxMobileSession
import com.squamed.core.mobileux.domain.MobileUxOfflineConflict
import com.squamed.core.mobileux.domain.MobileUxOfflineSyncBatch
import com.squamed.core.mobileux.domain.MobileUxPushToken
import com.squamed.core.mobileux.domain.MobileUxPwaConfig
import com.squamed.core.mobileux.domain.MobileUxTranslationEntry
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface MobileUxPwaConfigRepository : JpaRepository<MobileUxPwaConfig, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxPwaConfig>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxPwaConfig?
}

interface MobileUxPushTokenRepository : JpaRepository<MobileUxPushToken, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxPushToken>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxPushToken?
}

interface MobileUxMobileSessionRepository : JpaRepository<MobileUxMobileSession, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<MobileUxMobileSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxMobileSession?
}

interface MobileUxOfflineSyncBatchRepository : JpaRepository<MobileUxOfflineSyncBatch, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxOfflineSyncBatch>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxOfflineSyncBatch?
}

interface MobileUxOfflineConflictRepository : JpaRepository<MobileUxOfflineConflict, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxOfflineConflict>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxOfflineConflict?
}

interface MobileUxLocalePackRepository : JpaRepository<MobileUxLocalePack, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxLocalePack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxLocalePack?
}

interface MobileUxTranslationEntryRepository : JpaRepository<MobileUxTranslationEntry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxTranslationEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxTranslationEntry?
}

interface MobileUxAccessibilityAuditRepository : JpaRepository<MobileUxAccessibilityAudit, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxAccessibilityAudit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxAccessibilityAudit?
}

interface MobileUxLowLiteracyContentRepository : JpaRepository<MobileUxLowLiteracyContent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxLowLiteracyContent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxLowLiteracyContent?
}

interface MobileUxDeepLinkRepository : JpaRepository<MobileUxDeepLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<MobileUxDeepLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): MobileUxDeepLink?
}
