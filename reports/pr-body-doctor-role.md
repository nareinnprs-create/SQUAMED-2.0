You asked about doctors. The login exists — `doctor@demo.squamed.local` / `Demo@12345` — but checking it as the doctor found two real defects.

## What a doctor got before

Logging in as `doctor@demo.squamed.local` showed:

- sidebar: Patients, Task Inbox, Appointments, Emergency, Consultation, Laboratory, Radiology, Communication, AI, Scribe, Settings
- **no Orders** — the module a doctor works from was missing, because the `DOCTOR` role seed never held `orders:read:order`
- no Queue, and no permission to admit a patient to a ward
- landing page: the dashboard, which answered **"Your role does not include this area."**

## What changed

| Fix | Detail |
|---|---|
| **Role gap** | `V141` grants `DOCTOR` the reads a physician needs: `orders:read:order`, `queue:read:queue`, `ipd:write:admission` |
| **Role-aware landing** | The login page now routes to the first module the role can actually read, using the same nav model as the shell (`landingPath`) |
| Nav model extracted | `navItems` moved to `lib/nav-items.ts` so the layout and the login page share one source |

## Verified as the doctor

- lands on **Patients**, not a refused dashboard
- sidebar: Patients, Task Inbox, Appointments, **Queue**, Emergency, Consultation, **Orders**, Laboratory, Radiology, Communication, AI Assistant, AI Scribe, Settings
- header: **Hospital: Squamed Demo Hospital**
- patients list: "No patients found" — the demo hospital is empty

Doctor permissions went from 40 to **53**.

## Honest limits

- **The demo hospital has no patients.** The doctor's screen is correct and empty. A populated seed is the next piece, and without it a doctor demo has nothing to click.
- Frontend suite **157 tests**, typecheck and build green; backend compiles.
