package com.squamed.core.ecosystem.service

import com.squamed.core.hospitalconfig.domain.Hospital
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.resilience.service.SandboxService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

data class SandboxView(
  val hospitalId: UUID,
  val hospitalName: String,
  val seededPatients: Int,
  val sampleMrn: String?,
)

/**
 * 08.01: self-service sandbox. A developer gets a real hospital row flagged `sandbox`, seeded with
 * synthetic patients by 06.08's seeder - the same machinery the chunk-6 exit demo uses, so a sandbox
 * cannot drift into something production does not run.
 */
@Service
class SandboxProvisioningService(
  private val hospitalRepository: HospitalRepository,
  private val sandboxService: SandboxService,
) {
  companion object {
    private const val DEFAULT_PATIENTS = 3
  }

  @Transactional
  fun provision(
    developerName: String,
    requestedName: String?,
    patients: Int,
    actorId: UUID?,
  ): SandboxView {
    val count = if (patients in 1..500) patients else DEFAULT_PATIENTS
    val name = requestedName?.takeIf { it.isNotBlank() } ?: "Sandbox - ${developerName.take(80)}"
    val code =
      "SBX-" +
        UUID
          .randomUUID()
          .toString()
          .take(8)
          .uppercase()
    val hospital =
      hospitalRepository.save(
        Hospital(
          name = name,
          code = code,
          country = "QA",
          sandbox = true,
        ).also { it.createdBy = actorId },
      )
    sandboxService.enable(hospital.id!!, actorId)
    val seed = sandboxService.seed(hospital.id!!, count, actorId)
    return SandboxView(hospital.id!!, hospital.name, seed.created, seed.sampleMrn)
  }
}
