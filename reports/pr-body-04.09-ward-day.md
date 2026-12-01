The 04.09 report claimed the 200-dose eMAR ward day was "covered by `emarNursingCoreCoverage`". That test exercises a handful of doses. The claim is now true rather than generous.

## What is built

`emarWardDayCoverage` — a simulated ward day at the volume a ward actually generates:

- 8 patients × 5 prescriptions each, QID (6-hourly) × 5 doses = **200 doses across 24 hours**
- **180 administered**, each asserted to carry `administeredAt` and the administering nurse
- **20 omitted** with `PATIENT_REFUSED` and a reason, asserted on the stored row
- high-alert doses refused without a **distinct** second checker (`HIGH_ALERT_SECOND_CHECK_REQUIRED`), checked before any administration
- the ward's rows add up to exactly 200 at the end, each in one of the two terminal states

## What it caught

The clinical-safety gate fired on the first prescription: `ALLERGY_NOT_DOCUMENTED` (409). Every patient in the simulation now has allergy status recorded first — which is the rule working, at volume, rather than a test that quietly avoids it.

## Why it is a PIT and not a pilot

The **shadow run** — a real ward, real nurses, paper fallback — is the pilot activity the section still owes. A simulated day is a software exercise and belongs in the suite, where it runs on every change instead of once.

## What is still owed in 04.09

Ward shadow runs (pilot → ICU → OT, one week each), and the blood bank regulatory report format from the regulator.
