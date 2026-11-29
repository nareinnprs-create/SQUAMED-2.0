The chunk-2 exit owed "Orthanc/OHIF deployment config (MWL channel, viewer auth)". The archive and viewer are now in the dev stack with **authenticated** DICOMweb.

## What is built

| Piece | How |
|---|---|
| Orthanc | `orthancteam/orthanc:24.11.0`, DICOM on 4242, HTTP on 8042, DICOMweb enabled, `orthanc_data` volume, 512 MB cap |
| Viewer auth | `ORTHANC__AUTHENTICATION_ENABLED=true` with a registered user — unauthenticated `GET /system` returns **401**, verified |
| OHIF | `ohif/app:v3.9.2` on 3006 with a mounted `app-config.js` pointing its DICOMweb data source at Orthanc, 128 MB cap |

## Verified, not assumed

| Check | Result |
|---|---|
| `GET /system` with credentials | 200 |
| `GET /dicom-web/studies` with credentials | 200 |
| `GET /system` **without** credentials | **401** |
| `GET /` on OHIF | 200 |
| Steady-state memory | orthanc 28 MB / 512 MB, ohif 14 MB / 128 MB |

## Two honest notes

- **No healthcheck on Orthanc.** The image ships neither `curl` nor `wget`; a check that fails on a healthy service is worse than none, so readiness is the endpoint itself — the same pattern already used for HAPI. I found this by watching the container report `unhealthy` while `/system` answered 200, and checked the image rather than trusting the label.
- **MWL is still owed.** The modality worklist needs a plugin/Lua mapping from our rad orders to DICOM MWL responses, including service credentials for the callback. The archive, viewer and DICOMweb path are the parts that can be built without inventing that mapping.

Chunk-2's FINAL owed table is updated to say exactly that.
