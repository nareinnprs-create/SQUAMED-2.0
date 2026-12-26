package com.squamed.core.patengplus.repository

import com.squamed.core.patengplus.domain.PatEngPlusAbhaSession
import com.squamed.core.patengplus.domain.PatEngPlusEducationContent
import com.squamed.core.patengplus.domain.PatEngPlusEducationDelivery
import com.squamed.core.patengplus.domain.PatEngPlusFeedbackEntry
import com.squamed.core.patengplus.domain.PatEngPlusHomeCareOrder
import com.squamed.core.patengplus.domain.PatEngPlusIvrCall
import com.squamed.core.patengplus.domain.PatEngPlusPassGateScan
import com.squamed.core.patengplus.domain.PatEngPlusQueueWaitUpdate
import com.squamed.core.patengplus.domain.PatEngPlusUpiPaymentLink
import com.squamed.core.patengplus.domain.PatEngPlusWhatsappMessage
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PatEngPlusAbhaSessionRepository : JpaRepository<PatEngPlusAbhaSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusAbhaSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusAbhaSession?
}

interface PatEngPlusWhatsappMessageRepository : JpaRepository<PatEngPlusWhatsappMessage, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusWhatsappMessage>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusWhatsappMessage?
}

interface PatEngPlusIvrCallRepository : JpaRepository<PatEngPlusIvrCall, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusIvrCall>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusIvrCall?
}

interface PatEngPlusUpiPaymentLinkRepository : JpaRepository<PatEngPlusUpiPaymentLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusUpiPaymentLink>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusUpiPaymentLink?
}

interface PatEngPlusPassGateScanRepository : JpaRepository<PatEngPlusPassGateScan, UUID> {
  fun findByHospitalIdOrderByScannedAtDesc(hospitalId: UUID): List<PatEngPlusPassGateScan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusPassGateScan?
}

interface PatEngPlusEducationContentRepository : JpaRepository<PatEngPlusEducationContent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusEducationContent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusEducationContent?
}

interface PatEngPlusEducationDeliveryRepository : JpaRepository<PatEngPlusEducationDelivery, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusEducationDelivery>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusEducationDelivery?
}

interface PatEngPlusQueueWaitUpdateRepository : JpaRepository<PatEngPlusQueueWaitUpdate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusQueueWaitUpdate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusQueueWaitUpdate?
}

interface PatEngPlusFeedbackEntryRepository : JpaRepository<PatEngPlusFeedbackEntry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusFeedbackEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusFeedbackEntry?
}

interface PatEngPlusHomeCareOrderRepository : JpaRepository<PatEngPlusHomeCareOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PatEngPlusHomeCareOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PatEngPlusHomeCareOrder?
}
