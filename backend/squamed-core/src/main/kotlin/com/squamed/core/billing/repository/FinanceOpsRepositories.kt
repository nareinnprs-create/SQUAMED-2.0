package com.squamed.core.billing.repository

import com.squamed.core.billing.domain.CollectionReminder
import com.squamed.core.billing.domain.CreditFollowUp
import com.squamed.core.billing.domain.DoctorPayoutPayment
import com.squamed.core.billing.domain.PatientCreditEntry
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DoctorPayoutPaymentRepository : JpaRepository<DoctorPayoutPayment, UUID> {
  fun findByPayoutIdOrderByPaidOnDesc(payoutId: UUID): List<DoctorPayoutPayment>

  fun findByHospitalIdAndPayoutIdOrderByPaidOnDesc(
    hospitalId: UUID,
    payoutId: UUID,
  ): List<DoctorPayoutPayment>
}

interface PatientCreditEntryRepository : JpaRepository<PatientCreditEntry, UUID> {
  fun findByHospitalIdAndPatientIdOrderByOccurredAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<PatientCreditEntry>

  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<PatientCreditEntry>
}

interface CreditFollowUpRepository : JpaRepository<CreditFollowUp, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CreditFollowUp?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CreditFollowUp>

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<CreditFollowUp>
}

interface CollectionReminderRepository : JpaRepository<CollectionReminder, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CollectionReminder?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CollectionReminder>

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<CollectionReminder>

  fun findByHospitalIdAndInvoiceIdAndChannelAndStatus(
    hospitalId: UUID,
    invoiceId: UUID,
    channel: String,
    status: String,
  ): List<CollectionReminder>
}
