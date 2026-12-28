package com.squamed.core.workspace.service

import com.squamed.core.identity.service.UserAccessService
import com.squamed.core.workspace.api.CockpitActionView
import com.squamed.core.workspace.api.CockpitModuleView
import com.squamed.core.workspace.api.CockpitScopeView
import com.squamed.core.workspace.api.CockpitView
import org.springframework.stereotype.Service
import java.util.UUID

/**
 * Role/department cockpit for the web shell. The module catalog and permission map mirror
 * apps/web/src/lib/nav-items.ts and nav-entitlements.ts; a role allowlist narrows further.
 */
@Service
class WorkspaceCockpitService(
  private val userAccessService: UserAccessService,
) {
  private data class ModuleDef(
    val id: String,
    val label: String,
    val path: String,
    val permissions: List<String> = emptyList(),
  )

  fun cockpit(
    userId: UUID,
    hospitalId: UUID?,
  ): CockpitView {
    val access = userAccessService.accessFor(userId)
    val roleCodes = access.roles.sorted()
    val permissions = access.permissions
    val roleAllowed = allowedModuleIds(roleCodes)

    val modules =
      MODULES
        .filter { module ->
          module.id in roleAllowed &&
            (module.permissions.isEmpty() || module.permissions.any { RealtimePermissionMatcher.has(permissions, it) })
        }.map { module ->
          CockpitModuleView(
            id = module.id,
            label = module.label,
            path = module.path,
            permission = module.permissions.firstOrNull(),
          )
        }

    val actions =
      ACTIONS
        .filter { action ->
          action.moduleId in roleAllowed &&
            action.permissions.any { RealtimePermissionMatcher.has(permissions, it) }
        }.map { action ->
          CockpitActionView(
            id = action.id,
            label = action.label,
            path = action.path,
            permission = action.permissions.first(),
          )
        }

    val department = departmentFor(roleCodes)
    val locations = locationsFor(roleCodes)
    return CockpitView(
      roleCodes = roleCodes,
      hospitalId = hospitalId,
      department = department,
      landingPath = modules.firstOrNull()?.path ?: "/dashboard",
      modules = modules,
      actions = actions,
      scope = CockpitScopeView(hospitalId = hospitalId, department = department, locations = locations),
    )
  }

  private data class ActionDef(
    val id: String,
    val label: String,
    val path: String,
    val moduleId: String,
    val permissions: List<String>,
  )

  private fun allowedModuleIds(roles: Collection<String>): Set<String> {
    if (roles.isEmpty()) return emptySet()
    // An unknown role falls back to permission filtering only.
    if (roles.any { it !in ROLE_MODULES }) return ALL_MODULE_IDS
    return roles.flatMap { ROLE_MODULES[it].orEmpty() }.toSet()
  }

  private fun departmentFor(roles: List<String>): String {
    val first = roles.firstOrNull() ?: return "General"
    return DEPARTMENT_BY_ROLE[first] ?: first.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
  }

  private fun locationsFor(roles: List<String>): List<String> {
    val locations = linkedSetOf<String>()
    roles.forEach { role ->
      when {
        role in PHARMACY_ROLES -> {
          locations.addAll(
            listOf(
              "MAIN",
              "EMERGENCY",
              "OT",
              "ICU",
              "DIALYSIS",
              "ONCOLOGY_DAYCARE",
              "CATH_LAB",
              "LABOUR_ROOM",
              "NICU",
              "WARD",
              "CSSD",
            ),
          )
        }

        role == "ANAESTHESIOLOGIST" -> {
          locations.addAll(listOf("OT", "ICU"))
        }

        role in setOf("SURGEON", "OT_TECHNICIAN", "CSSD_TECHNICIAN") -> {
          locations.add("OT")
        }

        role in setOf("ICU_NURSE", "INTENSIVIST") || role.contains("ICU") -> {
          locations.add("ICU")
        }

        role in setOf("RMO", "RESIDENT_DOCTOR", "EMERGENCY_PHYSICIAN", "AMBULANCE_EMT") || role.contains("EMERGENCY") -> {
          locations.add("EMERGENCY")
        }

        role == "SECURITY_OFFICER" -> {
          locations.addAll(listOf("MAIN", "EMERGENCY"))
        }

        role.contains("OT_") -> {
          locations.add("OT")
        }

        else -> {
          Unit
        }
      }
    }
    if (locations.isEmpty()) locations.add("MAIN")
    return locations.toList()
  }

  private object RealtimePermissionMatcher {
    fun has(
      granted: Set<String>,
      required: String,
    ): Boolean =
      granted.any { permission ->
        if (permission == required) {
          true
        } else {
          val grantedParts = permission.split(":")
          val requiredParts = required.split(":")
          grantedParts.size >= 2 &&
            requiredParts.size >= 2 &&
            (grantedParts[0] == "*" || grantedParts[0] == requiredParts[0]) &&
            (grantedParts[1] == "*" || grantedParts[1] == requiredParts[1]) &&
            !(grantedParts.size > 2 && requiredParts.size > 2 && grantedParts[2] != "*" && grantedParts[2] != requiredParts[2])
        }
      }
  }

  companion object {
    private val MODULES =
      listOf(
        ModuleDef("dashboard", "Dashboard", "/dashboard", listOf("report:read:report")),
        ModuleDef("worklists", "Worklists", "/worklists", listOf("worklist:read:worklist")),
        ModuleDef("handoffs", "Handoffs", "/handoffs", listOf("workflow:read:handoff")),
        ModuleDef("command-centre", "Command Centre", "/command-centre", listOf("report:read:report")),
        ModuleDef("public-health", "Public Health", "/public-health", listOf("publichealth:read:case")),
        ModuleDef("config-studio", "Config Studio", "/config-studio", listOf("config:read:studio")),
        ModuleDef("cath-lab", "Cath Lab", "/cath-lab", listOf("cathlab:read:case")),
        ModuleDef("transplant", "Transplant", "/transplant", listOf("transplant:read:case")),
        ModuleDef("revenue-integrity", "Revenue Integrity", "/revenue-integrity", listOf("revenue:read:reconciliation")),
        ModuleDef("patient-engage", "Patient Engagement", "/patient-engage", listOf("patientengage:read:campaign")),
        ModuleDef("supply-compliance", "Supply Compliance", "/supply-compliance", listOf("supply:read:compliance")),
        ModuleDef("rcm-workbench", "RCM Workbench", "/rcm-workbench", listOf("rcmops:read:case")),
        ModuleDef("maternity-ops", "Maternity & NICU", "/maternity-ops", listOf("maternityops:read:case")),
        ModuleDef("transfusion", "Transfusion", "/transfusion", listOf("transfusion:read:case")),
        ModuleDef("critical-care", "Critical Care", "/critical-care", listOf("criticalcare:read:flow")),
        ModuleDef("group-ops", "Group Operations", "/group-ops", listOf("groupops:read:ops")),
        ModuleDef("ot-ops", "OT & CSSD", "/ot-ops", listOf("otops:read:case")),
        ModuleDef("dialysis-ops", "Dialysis Ops", "/dialysis-ops", listOf("dialysisops:read:case")),
        ModuleDef("oncology-ops", "Oncology Ops", "/oncology-ops", listOf("oncologyops:read:case")),
        ModuleDef("ai-clinical", "AI Clinical", "/ai-clinical", listOf("aiclinical:read:draft")),
        ModuleDef("mrd-ops", "MRD & Consent", "/mrd-ops", listOf("mrdops:read:case")),
        ModuleDef("licence-ops", "Licences & Inspection", "/licence-ops", listOf("licenceops:read:licence")),
        ModuleDef("community-ops", "Community & Outreach", "/community-ops", listOf("communityops:read:case")),
        ModuleDef("infection-ops", "Infection & AMR", "/infection-ops", listOf("infectionops:read:case")),
        ModuleDef("diagnostics-ops", "Diagnostics Ops", "/diagnostics-ops", listOf("diagnosticsops:read:case")),
        ModuleDef("pharmacy-ops", "Pharmacy Compliance", "/pharmacy-ops", listOf("pharmacyops:read:case")),
        ModuleDef("migration-ops", "Migration & Dual-run", "/migration-ops", listOf("migrationops:read:batch")),
        ModuleDef("ai-ops", "AI Operations", "/ai-ops", listOf("aiops:read:insight")),
        ModuleDef("patient-access", "Patient Access", "/patient-access", listOf("patientaccess:read:case")),
        ModuleDef("program-ops", "National Programs", "/program-ops", listOf("programops:read:case")),
        ModuleDef("ai-governance", "AI Governance", "/ai-governance", listOf("aigovernance:read:model")),
        ModuleDef("quality-ops", "Quality & Audit", "/quality-ops", listOf("qualityops:read:indicator")),
        ModuleDef("security-ops", "Security & Resilience", "/security-ops", listOf("securityops:read:assurance")),
        ModuleDef("support-ops", "Support Services", "/support-ops", listOf("supportops:read:asset")),
        ModuleDef("approvals", "HITL Approvals", "/approvals", listOf("hitlops:read:approval")),
        ModuleDef("admissions", "ADT Admissions", "/admissions", listOf("adtops:read:case")),
        ModuleDef("bed-board", "Bed Board", "/bed-board", listOf("adtops:read:case")),
        ModuleDef("discharge", "Discharge", "/discharge", listOf("adtops:read:case")),
        ModuleDef("cpoe", "CPOE & eMAR", "/cpoe", listOf("cpoeops:read:order")),
        ModuleDef("emergency-ops", "Emergency Ops", "/emergency-ops", listOf("emergencyops:read:case")),
        ModuleDef("icu-ops", "ICU / HDU Ops", "/icu-ops", listOf("icuops:read:case")),
        ModuleDef("ot-depth", "OT Depth", "/ot-depth", listOf("otdepthops:read:case")),
        ModuleDef("specialty-ops", "Specialty Clinics", "/specialty-ops", listOf("specialtyops:read:case")),
        ModuleDef("diagnostics-plus", "Diagnostics Plus", "/diagnostics-plus", listOf("diagnosticsplus:read:case")),
        ModuleDef("pharmacy-plus", "Pharmacy Clinical", "/pharmacy-plus", listOf("pharmacyplus:read:case")),
        ModuleDef("payer-ops", "Payer & Schemes", "/payer-ops", listOf("payerops:read:case")),
        ModuleDef("supply-plus", "Supply Chain Plus", "/supply-plus", listOf("supplyplus:read:case")),
        ModuleDef("facilities-ops", "Facilities & Support", "/facilities-ops", listOf("facilitiesops:read:case")),
        ModuleDef("hr-plus", "HR Compliance", "/hr-plus", listOf("hrplus:read:case")),
        ModuleDef("patient-plus", "Patient Experience Plus", "/patient-plus", listOf("patientplus:read:case")),
        ModuleDef("terminology", "Terminology & FHIR", "/terminology", listOf("terminology:read:registry")),
        ModuleDef("adapter-hub", "Adapter Hub", "/adapter-hub", listOf("adapterhub:read:hub")),
        ModuleDef("data-plus", "Data Platform Plus", "/data-plus", listOf("dataplus:read:data")),
        ModuleDef("enterprise-plus", "Enterprise Plus", "/enterprise-plus", listOf("enterpriseplus:read:ops")),
        ModuleDef("security-plus", "Security Plus", "/security-plus", listOf("securityplus:read:assurance")),
        ModuleDef("ai-2027", "AI 2027", "/ai-2027", listOf("ai2027:read:ai")),
        ModuleDef("ai-workflows", "AI Workflows", "/ai-workflows", listOf("aiflow:read:workflow")),
        ModuleDef("config-plus", "Config & Adoption", "/config-plus", listOf("configplus:read:studio")),
        ModuleDef("compliance-plus", "Compliance Plus", "/compliance-plus", listOf("complianceplus:read:compliance")),
        ModuleDef("blood-bank-plus", "Blood Bank Plus", "/blood-bank-plus", listOf("bloodbankplus:read:case")),
        ModuleDef("maternal-child", "Maternal & Child", "/maternal-child", listOf("maternalchild:read:case")),
        ModuleDef("programs-plus", "National Programs Plus", "/programs-plus", listOf("programsplus:read:case")),
        ModuleDef("onco-plus", "Onco/Transplant Plus", "/onco-plus", listOf("oncoplus:read:case")),
        ModuleDef("clinical-chart", "Clinical Chart", "/clinical-chart", listOf("clinicalchart:read:chart")),
        ModuleDef("clinical-pathways", "Clinical Pathways", "/clinical-pathways", listOf("clinicalpath:read:case")),
        ModuleDef("specialty-clinics", "Specialty Clinics", "/specialty-clinics", listOf("specclinic:read:case")),
        ModuleDef("consent-center", "Consent Center", "/consent-center", listOf("consentcenter:read:consent")),
        ModuleDef("emergency-protocols", "Emergency Protocols", "/emergency-protocols", listOf("emergproto:read:case")),
        ModuleDef("nursing-plus", "Nursing Plus", "/nursing-plus", listOf("nurseplus:read:ward")),
        ModuleDef("dialysis-plus", "Dialysis Plus", "/dialysis-plus", listOf("dialysisplus:read:case")),
        ModuleDef("paediatrics-plus", "Paediatrics Plus", "/paediatrics-plus", listOf("paedplus:read:case")),
        ModuleDef("rcm-depth", "RCM Depth", "/rcm-depth", listOf("rcmdepth:read:revenue")),
        ModuleDef("finance-depth", "Finance Depth", "/finance-depth", listOf("findepth:read:finance")),
        ModuleDef("hr-payroll", "HR Payroll", "/hr-payroll", listOf("hrpay:read:case")),
        ModuleDef("patient-engagement-plus", "Patient Engagement Plus", "/patient-engagement-plus", listOf("patengplus:read:case")),
        ModuleDef("staff-experience", "Staff Experience", "/staff-experience", listOf("staffexp:read:staff")),
        ModuleDef("enterprise-ops", "Enterprise Ops", "/enterprise-ops", listOf("entops:read:ops")),
        ModuleDef("imaging-ops", "Imaging & DICOM", "/imaging-ops", listOf("imagingops:read:imaging")),
        ModuleDef("realtime-ops", "Realtime Boards", "/realtime-ops", listOf("realtimeops:read:board")),
        ModuleDef("device-ops", "Device Telemetry", "/device-ops", listOf("deviceops:read:device")),
        ModuleDef("interop-cert", "Interop Certification", "/interop-cert", listOf("interopcert:read:cert")),
        ModuleDef("resilience-ops", "Resilience & DR", "/resilience-ops", listOf("resilops:read:resilience")),
        ModuleDef("security-console", "Security Console", "/security-console", listOf("secconsole:read:security")),
        ModuleDef("ai-production", "AI Production", "/ai-production", listOf("aiprod:read:ai")),
        ModuleDef("mobile-ux", "Mobile UX & Locales", "/mobile-ux", listOf("mobileux:read:ux")),
        ModuleDef("designer", "No-Code Designer", "/designer", listOf("designer:read:studio")),
        ModuleDef("clinical-content", "Clinical Content", "/clinical-content", listOf("clincontent:read:content")),
        ModuleDef("patient-mobile", "Patient Mobile", "/patient-mobile", listOf("patientmobile:read:app")),
        ModuleDef("workforce-plus", "Workforce Plus", "/workforce-plus", listOf("workforceplus:read:case")),
        ModuleDef("vendor-depth", "Vendor Portal", "/vendor-depth", listOf("vendordepth:read:supply")),
        ModuleDef("finance-ext", "Finance & Tax", "/finance-ext", listOf("finext:read:finance")),
        ModuleDef("dicom-viewer", "DICOM Viewer", "/dicom-viewer", listOf("dicomview:read:viewer")),
        ModuleDef("live-push", "Live Push", "/live-push", listOf("livepush:read:push")),
        ModuleDef("designer-canvas", "Designer Canvas", "/designer-canvas", listOf("canvasdesign:read:canvas")),
        ModuleDef("ai-execution", "AI Execution", "/ai-execution", listOf("aiexec:read:execution")),
        ModuleDef("ops-runner", "Ops Runner", "/ops-runner", listOf("opsrunner:read:runner")),
        ModuleDef("erp-adapter", "ERP & Tax Adapters", "/erp-adapter", listOf("erpadapter:read:erp")),
        ModuleDef("provider-ops", "Provider Ops", "/provider-ops", listOf("providerops:read:provider")),
        ModuleDef("scan-ops", "Scan & Labels", "/scan-ops", listOf("scanops:read:scan")),
        ModuleDef("locales-plus", "Locales & A11y", "/locales-plus", listOf("localeplus:read:locale")),
        ModuleDef("sandbox-runner", "Sandbox Runner", "/sandbox-runner", listOf("sandboxrun:read:sandbox")),
        ModuleDef("telehealth", "Telehealth", "/telehealth", listOf("clinicaltele:read:tele")),
        ModuleDef("ux-ops", "UX Foundation", "/ux-ops", listOf("uxops:read:ux")),
        ModuleDef("table-ops", "Data Tables", "/table-ops", listOf("tableops:read:table")),
        ModuleDef("form-kit", "Form Kit", "/form-kit", listOf("formkit:read:form")),
        ModuleDef("a11y-ops", "Accessibility", "/a11y-ops", listOf("a11yops:read:a11y")),
        ModuleDef("journeys", "Hospital Journeys", "/journeys", listOf("journeyops:read:journey")),
        ModuleDef("frontdesk", "Front Desk Counter", "/frontdesk", listOf("frontdeskflow:read:counter")),
        ModuleDef("opd-flow", "OPD Flow", "/opd-flow", listOf("opdflow:read:opd")),
        ModuleDef("ed-flow", "ED Flow Board", "/ed-flow", listOf("edflow:read:ed")),
        ModuleDef("ipd-flow", "IPD Flow", "/ipd-flow", listOf("ipdflow:read:ipd")),
        ModuleDef("ot-flow", "OT Flow", "/ot-flow", listOf("otflow:read:ot")),
        ModuleDef("pharmacy-counter", "Pharmacy Counter", "/pharmacy-counter", listOf("pharmacycounter:read:counter")),
        ModuleDef("lab-worklist", "Lab Worklist", "/lab-worklist", listOf("labflow:read:lab")),
        ModuleDef("radiology-worklist", "Radiology Worklist", "/radiology-worklist", listOf("radflow:read:rad")),
        ModuleDef("billing-counter", "Billing Counter", "/billing-counter", listOf("billingcounter:read:counter")),
        ModuleDef("insurance-counter", "Insurance Counter", "/insurance-counter", listOf("inscounter:read:case")),
        ModuleDef("setup-wizard", "Setup Wizard", "/setup-wizard", listOf("setupwizard:read:setup")),
        ModuleDef("workflow-engine", "Workflow Engine", "/workflow-engine", listOf("workflowengine:read:workflow")),
        ModuleDef("rules-engine", "Rules Engine", "/rules-engine", listOf("rulesengine:read:rule")),
        ModuleDef("charge-engine", "Charge Engine", "/charge-engine", listOf("chargeengine:read:charge")),
        ModuleDef("rcm-engine", "RCM Engine", "/rcm-engine", listOf("rcmengine:read:rcm")),
        ModuleDef("inventory-engine", "Inventory Engine", "/inventory-engine", listOf("inventoryengine:read:inventory")),
        ModuleDef("hitl-engine", "HITL Engine", "/hitl-engine", listOf("hitlengine:read:routing")),
        ModuleDef("consent-engine", "Consent Engine", "/consent-engine", listOf("consentengine:read:consent")),
        ModuleDef("abac-engine", "ABAC Engine", "/abac-engine", listOf("abacengine:read:abac")),
        ModuleDef("realtime-sync", "Realtime Sync", "/realtime-sync", listOf("realtimesync:read:sync")),
        ModuleDef("offline-engine", "Offline Engine", "/offline-engine", listOf("offlineengine:read:offline")),
        ModuleDef("print-engine", "Print & Report Engine", "/print-engine", listOf("printengine:read:print")),
        ModuleDef("search-engine", "Search Engine", "/search-engine", listOf("searchengine:read:search")),
        ModuleDef("role-cockpits", "Role Cockpits", "/role-cockpits", listOf("rolecockpit:read:cockpit")),
        ModuleDef("reliability-ops", "Reliability & Observability", "/reliability-ops", listOf("reliabilityops:read:reliability")),
        ModuleDef("content-i18n", "Translation Content", "/content-i18n", listOf("contenti18n:read:content")),
        ModuleDef("patients", "Patients", "/patients", listOf("patient:read:patient")),
        ModuleDef("ward", "Ward", "/ward", listOf("ipd:read:admission", "ipd:write:admission")),
        ModuleDef("nursing", "Nursing", "/nursing", listOf("nursing:read:nursing")),
        ModuleDef("surgery", "Theatre", "/surgery", listOf("surgery:read:surgery")),
        ModuleDef("icu", "ICU", "/icu", listOf("icu:read:icu")),
        ModuleDef("maternity", "Maternity", "/maternity", listOf("maternity:read:maternity")),
        ModuleDef("paediatrics", "Paediatrics", "/paediatrics", listOf("paediatrics:read:paediatrics")),
        ModuleDef("dialysis", "Dialysis", "/dialysis", listOf("dialysis:read:dialysis")),
        ModuleDef("oncology", "Oncology & Day Care", "/oncology", listOf("oncology:read:oncology")),
        ModuleDef("blood-bank", "Blood Bank", "/blood-bank", listOf("bloodbank:read:bloodbank")),
        ModuleDef("cssd", "CSSD", "/cssd", listOf("ops:read:ops")),
        ModuleDef("kitchen", "Kitchen", "/kitchen", listOf("kitchen:read:kitchen")),
        ModuleDef("therapy", "Therapy", "/therapy", listOf("allied:read:therapy")),
        ModuleDef("insurance", "Insurance", "/insurance", listOf("insurance:read:claim")),
        ModuleDef("finance", "Finance", "/finance", listOf("finance:read:finance")),
        ModuleDef("group", "Group", "/group", listOf("group:read:group")),
        ModuleDef("bi", "Executive View", "/bi", listOf("bi:read:bi")),
        ModuleDef("coding", "Coding", "/coding", listOf("him:read:coding")),
        ModuleDef("cx", "Patient Experience", "/cx", listOf("cx:read:cx")),
        ModuleDef("telemedicine", "Telemedicine", "/telemedicine", listOf("telemedicine:read:consult")),
        ModuleDef("imaging-ai", "Imaging AI", "/imaging-ai", listOf("imaging:read:ai")),
        ModuleDef("empi", "EMPI Review", "/empi", listOf("patient:merge:patient", "patient:merge:cosign")),
        ModuleDef("tasks", "Task Inbox", "/tasks", listOf("task:manage:task")),
        ModuleDef("quality", "Quality & Registers", "/quality", listOf("qms:read:qms")),
        ModuleDef("infection-control", "Infection Control", "/infection-control", listOf("ipc:read:ipc")),
        ModuleDef("audit", "Audit Viewer", "/audit", listOf("audit:read:audit")),
        ModuleDef("appointments", "Appointments", "/appointments", listOf("scheduling:read:appointment")),
        ModuleDef("reception", "Reception & Triage", "/reception", listOf("reception:read:visit")),
        ModuleDef("queue", "Queue", "/queue", listOf("queue:read:queue")),
        ModuleDef("emergency", "Emergency", "/emergency", listOf("emergency:read:emergency")),
        ModuleDef(
          "wallboard",
          "Wallboard",
          "/wallboard",
          listOf("emergency:read:emergency", "ipd:read:admission", "surgery:read:surgery"),
        ),
        ModuleDef("downtime", "Downtime Pack", "/downtime", listOf("queue:read:queue")),
        ModuleDef("consult", "Consultation", "/consult", listOf("encounter:read:encounter")),
        ModuleDef("orders", "Orders", "/orders", listOf("orders:read:order")),
        ModuleDef("laboratory", "Laboratory", "/laboratory", listOf("laboratory:read:lab")),
        ModuleDef("radiology", "Radiology", "/radiology", listOf("radiology:read:worklist")),
        ModuleDef("pharmacy", "Pharmacy", "/pharmacy", listOf("pharmacy:read:stock")),
        ModuleDef("billing", "Billing", "/billing", listOf("billing:read:invoice")),
        ModuleDef("communication", "Communication", "/communication", listOf("communication:read:message")),
        ModuleDef("workflow", "Workflow", "/workflow", listOf("workflow:read:workflow")),
        ModuleDef("integrations", "Integrations", "/integrations", listOf("integration:read:integration")),
        ModuleDef("developer", "Developer", "/developer", listOf("developer:read:app")),
        ModuleDef("marketplace", "Marketplace", "/marketplace", listOf("marketplace:read:listing")),
        ModuleDef("ai", "AI Assistant", "/ai", listOf("ai:chat:agent")),
        ModuleDef("scribe", "AI Scribe", "/scribe", listOf("ai:read:agent")),
        ModuleDef("procurement", "Procurement", "/procurement", listOf("ops:read:ops")),
        ModuleDef("hr", "HR & Workforce", "/hr", listOf("hr:read:hr")),
        ModuleDef("master-data", "Master Data", "/master-data", listOf("master-data:read:catalog")),
        ModuleDef("hospital-config", "Hospital Config", "/hospital-config", listOf("hospital-config:read:hospital")),
        ModuleDef("onboarding", "Go-Live & Onboarding", "/onboarding", listOf("onboarding:read:onboarding")),
        ModuleDef("platform-ops", "Platform Ops", "/platform-ops", listOf("platform-ops:read:observability")),
        ModuleDef("settings", "Settings", "/settings"),
      )

    private val ALL_MODULE_IDS = MODULES.map { it.id }.toSet()

    private val READ_ONLY_MODULES =
      ALL_MODULE_IDS -
        setOf(
          "workflow",
          "integrations",
          "developer",
          "marketplace",
          "ai",
          "scribe",
          "procurement",
          "hospital-config",
          "onboarding",
          "platform-ops",
          "settings",
          "config-studio",
          "revenue-integrity",
          "patient-engage",
          "supply-compliance",
          "rcm-workbench",
          "group-ops",
        )

    private val ADMIN_MODULES = ALL_MODULE_IDS

    private val CLINICAL_MODULES =
      setOf(
        "dashboard",
        "worklists",
        "handoffs",
        "public-health",
        "cath-lab",
        "transplant",
        "patient-engage",
        "maternity-ops",
        "transfusion",
        "critical-care",
        "ot-ops",
        "dialysis-ops",
        "oncology-ops",
        "ai-clinical",
        "mrd-ops",
        "licence-ops",
        "community-ops",
        "infection-ops",
        "diagnostics-ops",
        "pharmacy-ops",
        "ai-ops",
        "patient-access",
        "program-ops",
        "quality-ops",
        "support-ops",
        "approvals",
        "admissions",
        "bed-board",
        "discharge",
        "cpoe",
        "emergency-ops",
        "icu-ops",
        "ot-depth",
        "specialty-ops",
        "diagnostics-plus",
        "pharmacy-plus",
        "patient-plus",
        "terminology",
        "adapter-hub",
        "security-plus",
        "ai-2027",
        "ai-workflows",
        "compliance-plus",
        "blood-bank-plus",
        "maternal-child",
        "programs-plus",
        "onco-plus",
        "clinical-chart",
        "clinical-pathways",
        "specialty-clinics",
        "consent-center",
        "emergency-protocols",
        "nursing-plus",
        "dialysis-plus",
        "paediatrics-plus",
        "rcm-depth",
        "patient-engagement-plus",
        "staff-experience",
        "imaging-ops",
        "realtime-ops",
        "device-ops",
        "clinical-content",
        "workforce-plus",
        "dicom-viewer",
        "live-push",
        "ai-execution",
        "scan-ops",
        "telehealth",
        "patients",
        "ward",
        "nursing",
        "surgery",
        "icu",
        "maternity",
        "paediatrics",
        "dialysis",
        "oncology",
        "blood-bank",
        "therapy",
        "emergency",
        "consult",
        "orders",
        "laboratory",
        "radiology",
        "pharmacy",
        "appointments",
        "queue",
        "wallboard",
        "telemedicine",
        "imaging-ai",
        "tasks",
        "communication",
        "ai",
        "scribe",
        "settings",
        "announcements",
      )

    private val DOCTOR_MODULES =
      CLINICAL_MODULES + setOf("blood-bank", "downtime")

    private val NURSE_MODULES =
      setOf(
        "dashboard",
        "worklists",
        "public-health",
        "cath-lab",
        "transplant",
        "maternity-ops",
        "transfusion",
        "critical-care",
        "ot-ops",
        "dialysis-ops",
        "oncology-ops",
        "ai-clinical",
        "mrd-ops",
        "licence-ops",
        "community-ops",
        "infection-ops",
        "diagnostics-ops",
        "pharmacy-ops",
        "ai-ops",
        "patient-access",
        "program-ops",
        "quality-ops",
        "support-ops",
        "approvals",
        "admissions",
        "bed-board",
        "discharge",
        "cpoe",
        "emergency-ops",
        "icu-ops",
        "ot-depth",
        "diagnostics-plus",
        "pharmacy-plus",
        "patient-plus",
        "ai-2027",
        "blood-bank-plus",
        "maternal-child",
        "programs-plus",
        "clinical-chart",
        "nursing-plus",
        "dialysis-plus",
        "paediatrics-plus",
        "patient-engagement-plus",
        "imaging-ops",
        "realtime-ops",
        "device-ops",
        "clinical-content",
        "dicom-viewer",
        "live-push",
        "scan-ops",
        "telehealth",
        "patients",
        "ward",
        "nursing",
        "emergency",
        "laboratory",
        "radiology",
        "pharmacy",
        "queue",
        "consult",
        "orders",
        "appointments",
        "wallboard",
        "maternity",
        "paediatrics",
        "icu",
        "blood-bank",
        "therapy",
        "tasks",
        "communication",
        "ai",
        "scribe",
        "settings",
        "announcements",
      )

    private val PHARMACY_MODULES =
      setOf(
        "dashboard",
        "worklists",
        "handoffs",
        "patients",
        "pharmacy",
        "procurement",
        "supply-compliance",
        "pharmacy-ops",
        "pharmacy-plus",
        "supply-plus",
        "approvals",
        "master-data",
        "billing",
        "orders",
        "ward",
        "laboratory",
        "radiology",
        "emergency",
        "oncology",
        "tasks",
        "communication",
        "ai",
        "scribe",
        "settings",
        "announcements",
      )

    private val BILLING_MODULES =
      setOf(
        "dashboard",
        "worklists",
        "handoffs",
        "revenue-integrity",
        "supply-compliance",
        "rcm-workbench",
        "payer-ops",
        "approvals",
        "patients",
        "billing",
        "reception",
        "pharmacy",
        "insurance",
        "appointments",
        "queue",
        "tasks",
        "communication",
        "settings",
        "announcements",
      )

    private val TPA_MODULES =
      setOf(
        "dashboard",
        "worklists",
        "handoffs",
        "revenue-integrity",
        "rcm-workbench",
        "insurance",
        "billing",
        "patients",
        "appointments",
        "tasks",
        "communication",
        "settings",
        "announcements",
      )

    private val RECEPTION_MODULES =
      setOf(
        "dashboard",
        "worklists",
        "handoffs",
        "patient-engage",
        "patient-plus",
        "admissions",
        "bed-board",
        "discharge",
        "patients",
        "reception",
        "queue",
        "appointments",
        "emergency",
        "billing",
        "pharmacy",
        "wallboard",
        "insurance",
        "tasks",
        "communication",
        "settings",
        "announcements",
      )

    private val ROLE_MODULES: Map<String, Set<String>> =
      mapOf(
        "SYSTEM_ADMIN" to ADMIN_MODULES,
        "HOSPITAL_ADMIN" to ADMIN_MODULES,
        "DEPARTMENT_ADMIN" to ADMIN_MODULES,
        "CEO" to ADMIN_MODULES,
        "CFO" to ADMIN_MODULES,
        "CMO" to ADMIN_MODULES,
        "COO" to ADMIN_MODULES,
        "GROUP_ADMIN" to ADMIN_MODULES,
        "GROUP_AUDITOR" to ADMIN_MODULES,
        "READ_ONLY_VIEWER" to READ_ONLY_MODULES,
        "NURSE" to NURSE_MODULES,
        "WARD_NURSE" to NURSE_MODULES,
        "EMERGENCY_NURSE" to NURSE_MODULES,
        "ICU_NURSE" to NURSE_MODULES,
        "OT_NURSE" to (NURSE_MODULES + setOf("surgery", "cssd")),
        "LABOUR_ROOM_NURSE" to NURSE_MODULES,
        "ONCOLOGY_NURSE" to NURSE_MODULES,
        "DIALYSIS_TECHNICIAN" to NURSE_MODULES,
        "WARD_MANAGER" to (NURSE_MODULES + setOf("workforce-plus")),
        "ICU_MANAGER" to (NURSE_MODULES + setOf("device-ops")),
        "INFECTION_CONTROL_NURSE" to (NURSE_MODULES + setOf("infection-control", "quality")),
        "DOCTOR" to DOCTOR_MODULES,
        "EMERGENCY_PHYSICIAN" to DOCTOR_MODULES,
        "ICU_PHYSICIAN" to DOCTOR_MODULES,
        "PAEDIATRICIAN" to DOCTOR_MODULES,
        "OBSTETRICIAN" to DOCTOR_MODULES,
        "NEONATOLOGIST" to DOCTOR_MODULES,
        "ONCOLOGIST" to DOCTOR_MODULES,
        "NEPHROLOGIST" to DOCTOR_MODULES,
        "SURGEON" to (DOCTOR_MODULES + setOf("surgery")),
        "ANAESTHESIOLOGIST" to (DOCTOR_MODULES + setOf("surgery", "icu")),
        "RMO" to DOCTOR_MODULES,
        "RESIDENT_DOCTOR" to DOCTOR_MODULES,
        "VISITING_CONSULTANT" to DOCTOR_MODULES,
        "DIETITIAN" to
          setOf(
            "dashboard",
            "kitchen",
            "ward",
            "patients",
            "worklists",
            "support-ops",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "QUALITY_HEAD" to
          setOf(
            "dashboard",
            "quality",
            "quality-ops",
            "licence-ops",
            "compliance-plus",
            "security-plus",
            "audit",
            "infection-control",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "NABH" to
          setOf(
            "dashboard",
            "quality",
            "quality-ops",
            "licence-ops",
            "compliance-plus",
            "audit",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "NABH_COORDINATOR" to
          setOf(
            "dashboard",
            "quality",
            "quality-ops",
            "licence-ops",
            "compliance-plus",
            "audit",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "IT_ADMIN" to
          setOf(
            "dashboard",
            "platform-ops",
            "integrations",
            "adapter-hub",
            "interop-cert",
            "security-console",
            "security-ops",
            "security-plus",
            "resilience-ops",
            "reliability-ops",
            "ai-ops",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "CISO" to
          setOf(
            "dashboard",
            "security-console",
            "security-ops",
            "security-plus",
            "resilience-ops",
            "compliance-plus",
            "interop-cert",
            "enterprise-ops",
            "audit",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "AI_GOVERNANCE_OFFICER" to
          setOf(
            "dashboard",
            "ai-governance",
            "ai-ops",
            "ai-production",
            "ai-2027",
            "ai-workflows",
            "ai-execution",
            "approvals",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "PROGRAM_COORDINATOR" to
          setOf(
            "dashboard",
            "program-ops",
            "programs-plus",
            "community-ops",
            "patients",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "PROGRAM_MANAGER" to
          setOf(
            "dashboard",
            "program-ops",
            "programs-plus",
            "community-ops",
            "patients",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "ASHA" to
          setOf(
            "dashboard",
            "program-ops",
            "programs-plus",
            "community-ops",
            "patients",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "COMMUNITY_HEALTH_WORKER" to
          setOf(
            "dashboard",
            "program-ops",
            "programs-plus",
            "community-ops",
            "patients",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "PHARMACIST" to PHARMACY_MODULES,
        "PHARMACY_ASSISTANT" to PHARMACY_MODULES,
        "CASHIER" to BILLING_MODULES,
        "BILLING_STAFF" to BILLING_MODULES,
        "BILLING_SUPERVISOR" to (BILLING_MODULES + setOf("finance")),
        "FINANCE_MANAGER" to
          setOf(
            "dashboard",
            "worklists",
            "billing",
            "finance",
            "insurance",
            "group",
            "bi",
            "audit",
            "procurement",
            "patients",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "TPA_INSURANCE_DESK" to TPA_MODULES,
        "RECEPTIONIST" to RECEPTION_MODULES,
        "FRONT_DESK" to RECEPTION_MODULES,
        "CONTACT_CENTRE_AGENT" to
          setOf(
            "dashboard",
            "appointments",
            "reception",
            "patients",
            "queue",
            "communication",
            "tasks",
            "settings",
            "announcements",
          ),
        "PATIENT_EXPERIENCE_OFFICER" to
          setOf(
            "dashboard",
            "cx",
            "patients",
            "communication",
            "appointments",
            "tasks",
            "settings",
            "announcements",
          ),
        "LAB_TECHNICIAN" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "laboratory",
            "ward",
            "consult",
            "orders",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "PHLEBOTOMIST" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "laboratory",
            "ward",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "PATHOLOGIST" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "laboratory",
            "ward",
            "consult",
            "orders",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "RADIOLOGIST" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "radiology",
            "imaging-ai",
            "consult",
            "orders",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "RADIOLOGY_TECHNICIAN" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "radiology",
            "imaging-ai",
            "consult",
            "orders",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "THERAPIST" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "therapy",
            "appointments",
            "consult",
            "orders",
            "tasks",
            "communication",
            "ai",
            "scribe",
            "settings",
            "announcements",
          ),
        "MEDICAL_CODER" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "coding",
            "consult",
            "orders",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "MRD_OFFICER" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "coding",
            "audit",
            "quality",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "HR_ADMIN" to
          setOf(
            "dashboard",
            "hr",
            "worklists",
            "master-data",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "PROCUREMENT_OFFICER" to
          setOf(
            "dashboard",
            "procurement",
            "master-data",
            "finance",
            "pharmacy",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "CSSD_TECHNICIAN" to
          setOf(
            "dashboard",
            "cssd",
            "surgery",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "KITCHEN_STAFF" to
          setOf(
            "dashboard",
            "kitchen",
            "ward",
            "patients",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "QMS_OFFICER" to
          setOf(
            "dashboard",
            "quality",
            "audit",
            "infection-control",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "FACILITIES_OFFICER" to
          setOf(
            "dashboard",
            "hospital-config",
            "platform-ops",
            "downtime",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "OT_TECHNICIAN" to
          setOf(
            "dashboard",
            "surgery",
            "cssd",
            "worklists",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "BLOOD_BANK_TECHNICIAN" to
          setOf(
            "dashboard",
            "blood-bank",
            "worklists",
            "patients",
            "laboratory",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
        "ADMISSION_DISCHARGE_DESK" to
          setOf(
            "dashboard",
            "worklists",
            "patients",
            "ward",
            "reception",
            "queue",
            "appointments",
            "billing",
            "tasks",
            "communication",
            "settings",
            "announcements",
          ),
      )

    private val PHARMACY_ROLES = setOf("PHARMACIST", "PHARMACY_ASSISTANT")

    private val DEPARTMENT_BY_ROLE: Map<String, String> =
      mapOf(
        "SYSTEM_ADMIN" to "Platform Administration",
        "HOSPITAL_ADMIN" to "Hospital Administration",
        "DEPARTMENT_ADMIN" to "Department Administration",
        "GROUP_ADMIN" to "Group Administration",
        "GROUP_AUDITOR" to "Group Audit",
        "CEO" to "Executive",
        "CFO" to "Finance",
        "CMO" to "Medical Administration",
        "COO" to "Operations",
        "DOCTOR" to "Clinical",
        "SURGEON" to "Surgery",
        "ANAESTHESIOLOGIST" to "Anaesthesia",
        "RMO" to "Emergency",
        "RESIDENT_DOCTOR" to "Clinical",
        "VISITING_CONSULTANT" to "Clinical",
        "NURSE" to "Nursing",
        "WARD_NURSE" to "Nursing",
        "EMERGENCY_NURSE" to "Emergency Nursing",
        "ICU_NURSE" to "Critical Care Nursing",
        "OT_NURSE" to "Operation Theatre",
        "LABOUR_ROOM_NURSE" to "Labour Room",
        "ONCOLOGY_NURSE" to "Oncology",
        "DIALYSIS_TECHNICIAN" to "Dialysis",
        "WARD_MANAGER" to "Nursing Administration",
        "ICU_MANAGER" to "Critical Care",
        "EMERGENCY_PHYSICIAN" to "Emergency",
        "ICU_PHYSICIAN" to "Critical Care",
        "PAEDIATRICIAN" to "Paediatrics",
        "OBSTETRICIAN" to "Obstetrics & Gynaecology",
        "NEONATOLOGIST" to "Neonatology",
        "ONCOLOGIST" to "Oncology",
        "NEPHROLOGIST" to "Nephrology",
        "DIETITIAN" to "Clinical Nutrition",
        "QUALITY_HEAD" to "Quality",
        "NABH" to "Quality & Accreditation",
        "NABH_COORDINATOR" to "Quality & Accreditation",
        "IT_ADMIN" to "Information Technology",
        "CISO" to "Information Security",
        "AI_GOVERNANCE_OFFICER" to "AI Governance",
        "PROGRAM_COORDINATOR" to "National Programs",
        "PROGRAM_MANAGER" to "National Programs",
        "ASHA" to "Community Health",
        "COMMUNITY_HEALTH_WORKER" to "Community Health",
        "INFECTION_CONTROL_NURSE" to "Infection Control",
        "PHARMACIST" to "Pharmacy",
        "PHARMACY_ASSISTANT" to "Pharmacy",
        "LAB_TECHNICIAN" to "Laboratory",
        "PATHOLOGIST" to "Laboratory",
        "PHLEBOTOMIST" to "Laboratory",
        "RADIOLOGIST" to "Radiology",
        "RADIOLOGY_TECHNICIAN" to "Radiology",
        "RECEPTIONIST" to "Reception",
        "FRONT_DESK" to "Reception",
        "CONTACT_CENTRE_AGENT" to "Contact Centre",
        "PATIENT_EXPERIENCE_OFFICER" to "Patient Experience",
        "BILLING_STAFF" to "Billing",
        "BILLING_SUPERVISOR" to "Billing",
        "CASHIER" to "Billing",
        "FINANCE_MANAGER" to "Finance",
        "TPA_INSURANCE_DESK" to "Insurance",
        "MEDICAL_CODER" to "Health Information Management",
        "MRD_OFFICER" to "Health Information Management",
        "HR_ADMIN" to "Human Resources",
        "PROCUREMENT_OFFICER" to "Procurement",
        "CSSD_TECHNICIAN" to "CSSD",
        "KITCHEN_STAFF" to "Kitchen",
        "QMS_OFFICER" to "Quality",
        "FACILITIES_OFFICER" to "Facilities",
        "OT_TECHNICIAN" to "Surgery",
        "BLOOD_BANK_TECHNICIAN" to "Blood Bank",
        "BIOMEDICAL_ENGINEER" to "Biomedical Engineering",
        "SECURITY_OFFICER" to "Security",
        "AMBULANCE_EMT" to "Emergency Medical Services",
        "HOUSEKEEPING_SUPERVISOR" to "Housekeeping",
        "TRANSPLANT_COORDINATOR" to "Transplant Coordination",
        "DPO" to "Data Protection",
        "NABH_COORDINATOR" to "Quality & Accreditation",
        "THERAPIST" to "Therapy",
        "READ_ONLY_VIEWER" to "Read-only Access",
      )

    private val ACTIONS =
      listOf(
        ActionDef("new-patient", "Register patient", "/patients/new", "patients", listOf("patient:write:patient")),
        ActionDef(
          "new-appointment",
          "Book appointment",
          "/appointments/new",
          "appointments",
          listOf("scheduling:write:appointment", "scheduling:write:schedule"),
        ),
        ActionDef("triage", "Triage walk-in", "/reception", "reception", listOf("queue:triage:queue")),
        ActionDef("new-encounter", "Start consultation", "/consult", "consult", listOf("encounter:write:encounter")),
        ActionDef("new-order", "Place order", "/orders", "orders", listOf("orders:write:order")),
        ActionDef("dispense", "Dispense prescription", "/pharmacy", "pharmacy", listOf("pharmacy:write:dispense", "pharmacy:write:opd_sale")),
        ActionDef("collect-payment", "Collect payment", "/billing", "billing", listOf("billing:collect:payment")),
        ActionDef("request-admission", "Request admission", "/ward", "ward", listOf("ipd:request:admission")),
        ActionDef("admit-patient", "Admit patient", "/ward", "ward", listOf("ipd:write:admission")),
        ActionDef("submit-claim", "Submit insurance claim", "/insurance", "insurance", listOf("insurance:manage:claim")),
      )
  }
}
