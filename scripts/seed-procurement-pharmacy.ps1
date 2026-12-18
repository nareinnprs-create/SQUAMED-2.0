# Seeds a procurement-to-pharmacy demo flow against a running API.
#
#   pwsh scripts/seed-procurement-pharmacy.ps1
#   pwsh scripts/seed-procurement-pharmacy.ps1 -Base http://host:8080
#
# Creates (when absent) a vendor, a pharmacy-linked drug, an approved requisition, a purchase order
# and a goods receipt with batch/expiry, so the procurement and pharmacy screens open onto real rows.
# Safe to re-run: existing vendor/drug/requisition are reused or skipped.

param(
  [string]$Base = 'http://localhost:8080',
  [string]$AdminEmail = 'admin@squamed.local',
  [string]$AdminPassword = 'Admin@12345'
)

$ErrorActionPreference = 'Stop'
$ApiBase = "$Base/api/v1"

function Api($method, $path, $body, $token) {
  $headers = @{}
  if ($token) { $headers['Authorization'] = "Bearer $token" }
  $params = @{ Method = $method; Uri = "$ApiBase$path"; Headers = $headers; TimeoutSec = 120 }
  if ($null -ne $body) {
    $params['ContentType'] = 'application/json'
    $params['Body'] = ($body | ConvertTo-Json -Depth 10 -Compress)
  }
  return Invoke-RestMethod @params
}

$login = Api POST '/auth/login' @{ username = $AdminEmail; password = $AdminPassword } $null
$token = $login.data.accessToken
if (-not $token) { throw "Cannot log in as $AdminEmail - is the app running on $Base?" }

$vendors = (Api GET '/ops/procurement/vendors' $null $token).data
$vendor = $vendors | Where-Object { $_.code -eq 'VEND-DEMO-01' } | Select-Object -First 1
if (-not $vendor) {
  $vendor = (Api POST '/ops/procurement/vendors' @{
      code = 'VEND-DEMO-01'
      name = 'Squamed Demo Pharma Supplies'
      contactPerson = 'Demo Desk'
      phone = '020-00000000'
      email = 'vendor@demo.squamed.local'
      taxId = 'DEMO-GSTIN'
    } $token).data
  Write-Output "Created vendor $($vendor.code)"
} else {
  Write-Output "Vendor $($vendor.code) already exists"
}

$drugs = (Api GET '/master-data/drugs?search=PARA-DEMO&size=10' $null $token).data
$drug = $drugs | Where-Object { $_.code -eq 'PARA-DEMO' } | Select-Object -First 1
if (-not $drug) {
  $drug = (Api POST '/master-data/drugs' @{
      code = 'PARA-DEMO'
      name = 'Paracetamol 500mg'
      category = 'General'
      unit = 'tab'
      schedule = 'OTC'
      isActive = $true
    } $token).data
  Write-Output "Created drug $($drug.code)"
} else {
  Write-Output "Drug $($drug.code) already exists"
}

$requisitions = (Api GET '/ops/procurement/requisitions' $null $token).data
$existing = $requisitions | Where-Object { $_.notes -eq 'Seed: pharmacy GRN demo' } | Select-Object -First 1
if ($existing) {
  Write-Output "Seed requisition $($existing.number) already exists"
  exit 0
}

$requisition = (Api POST '/ops/procurement/requisitions' @{
    department = 'Pharmacy'
    notes = 'Seed: pharmacy GRN demo'
    lines = @(
      @{
        itemCode = $drug.code
        itemName = $drug.name
        quantity = 50
        unitPriceInr = 2.5
        drugId = $drug.id
      }
    )
  } $token).data
Write-Output "Created requisition $($requisition.number)"

Api POST "/ops/procurement/requisitions/$($requisition.id)/status" @{ status = 'SUBMITTED' } $token | Out-Null
Api POST "/ops/procurement/requisitions/$($requisition.id)/status" @{ status = 'APPROVED' } $token | Out-Null

$order = (Api POST "/ops/procurement/requisitions/$($requisition.id)/order" @{ vendorId = $vendor.id } $token).data
Write-Output "Issued purchase order $($order.number)"

$expiry = (Get-Date).AddDays(365).ToString('yyyy-MM-dd')
$receipt = (Api POST "/ops/procurement/orders/$($order.id)/receive" @{
    notes = 'Seed GRN into pharmacy stock'
    lines = @(
      @{
        itemCode = $drug.code
        quantity = 50
        drugId = $drug.id
        batchNumber = 'SEED-BATCH-01'
        expiryDate = $expiry
        unitPrice = 2.5
        schedule = 'OTC'
      }
    )
  } $token).data
Write-Output "Recorded goods receipt $($receipt.number) - pharmacy stock batch SEED-BATCH-01 added"
