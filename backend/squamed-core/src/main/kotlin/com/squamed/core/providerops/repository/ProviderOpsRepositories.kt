package com.squamed.core.providerops.repository

import com.squamed.core.providerops.domain.AbhaOauthSession
import com.squamed.core.providerops.domain.IvrCallRequest
import com.squamed.core.providerops.domain.ProviderAccount
import com.squamed.core.providerops.domain.ProviderCallback
import com.squamed.core.providerops.domain.ProviderMessage
import com.squamed.core.providerops.domain.SendAttempt
import com.squamed.core.providerops.domain.UpiQr
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ProviderAccountRepository : JpaRepository<ProviderAccount, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProviderAccount>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProviderAccount?
}

interface ProviderMessageRepository : JpaRepository<ProviderMessage, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProviderMessage>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProviderMessage?
}

interface SendAttemptRepository : JpaRepository<SendAttempt, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SendAttempt>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SendAttempt?

  fun countByHospitalIdAndMessageId(
    hospitalId: UUID,
    messageId: UUID,
  ): Long
}

interface ProviderCallbackRepository : JpaRepository<ProviderCallback, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ProviderCallback>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ProviderCallback?
}

interface UpiQrRepository : JpaRepository<UpiQr, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<UpiQr>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): UpiQr?
}

interface AbhaOauthSessionRepository : JpaRepository<AbhaOauthSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbhaOauthSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbhaOauthSession?
}

interface IvrCallRequestRepository : JpaRepository<IvrCallRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<IvrCallRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): IvrCallRequest?
}
