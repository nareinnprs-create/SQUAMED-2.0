# Applies the Indian transactional/demo data migrations (V299, V300) and reports seeded row counts.
# The migrations are idempotent, so this is safe to re-run. On a normal app boot Flyway applies them
# automatically; use this script to seed an already-migrated database or to verify the hosted demo.
#
#   pwsh scripts/seed-india-transactions.ps1
#   pwsh scripts/seed-india-transactions.ps1 -Container squamed-postgres -Database squamed -DbUser squamed

param(
  [string]$Container = 'squamed-postgres',
  [string]$Database = 'squamed',
  [string]$DbUser = 'squamed',
  [switch]$VerifyOnly
)

$ErrorActionPreference = 'Stop'
$migrationDir = Join-Path $PSScriptRoot '..\backend\squamed-core\src\main\resources\db\migration'
$files = @('V299__india_transactions_foundation_opd_ipd_ed.sql', 'V300__india_transactions_specialties_compliance_platform.sql')

$running = docker inspect -f '{{.State.Running}}' $Container 2>$null
if ($running -ne 'true') {
  throw "Postgres container '$Container' is not running. Start the stack first (see scripts/demo-all.ps1)."
}

if (-not $VerifyOnly) {
  foreach ($name in $files) {
    $path = Join-Path $migrationDir $name
    if (-not (Test-Path $path)) { throw "Missing migration $path" }
    $remote = "/tmp/$name"
    docker cp $path "${Container}:$remote" | Out-Null
    docker exec $Container psql -v ON_ERROR_STOP=1 -q -U $DbUser -d $Database -f $remote
    if ($LASTEXITCODE -ne 0) { throw "Failed applying $name" }
  }
}

$sql = @'
select 'patients (INP)' as metric, count(*)::text as value from patient.patient_record where mrn like 'INP-%'
union all select 'opd_encounters', count(*)::text from clinical.encounter e join patient.patient_record p on p.id=e.patient_id where p.mrn like 'INP-%'
union all select 'ipd_admissions', count(*)::text from ipd.admission a join patient.patient_record p on p.id=a.patient_id where p.mrn like 'INP-%'
union all select 'invoices', count(*)::text from billing.invoice i join patient.patient_record p on p.id=i.patient_id where p.mrn like 'INP-%'
union all select 'payments', count(*)::text from billing.payment pay join patient.patient_record p on p.id=pay.patient_id where p.mrn like 'INP-%'
union all select 'lab_orders', count(*)::text from laboratory.lab_order l join patient.patient_record p on p.id=l.patient_id where p.mrn like 'INP-%'
union all select 'radiology_orders', count(*)::text from radiology.rad_order r join patient.patient_record p on p.id=r.patient_id where p.mrn like 'INP-%'
union all select 'ed_registrations', count(*)::text from emergency.emergency_registration
union all select 'pharmacy_sales', count(*)::text from pharmacy.opd_sale
union all select 'purchase_orders', count(*)::text from ops.purchase_order
union all select 'hr_payroll_lines', count(*)::text from hr.payroll_line
union all select 'finance_journals', count(*)::text from finance.journal_entry
union all select 'qms_incidents', count(*)::text from qms.incident
union all select 'ai_outputs', count(*)::text from ai.output_record
order by 1;
'@

$out = $sql | docker exec -i $Container psql -U $DbUser -d $Database -At -F ' | '
if ($LASTEXITCODE -ne 0) { throw 'Count verification failed' }
$out | ForEach-Object { Write-Output $_ }
