08.04 owed image digest pinning. This pins the in-cluster dependencies of the on-prem component and records exactly what is *not* pinned, with the reason.

## What changed

| Image | Pinned digest (index) |
|---|---|
| `postgres:16-alpine` | `sha256:9d9e487c1bd6413c52ccb3c02f46c8e37fa1e1d1a32a84519eb4e68d0ad1da30` |
| `redis:7-alpine` | `sha256:e4ee3e03ce8f75471f40937a7c6b2b0e500390b6812fcdf5cb32c01295ded446` |

Digests resolved with `docker manifest inspect` (index digests, so the runtime still picks the right platform manifest). All six overlays render: `kubectl kustomize` green for cloud, edge, hybrid, on-prem, private-cloud, sovereign.

## What I deliberately did not pin

**The dev compose file.** Pinning there changes the image reference string, so Compose would recreate all 15 containers on the next `up` — a restart of the local stack for no runtime benefit, because the running containers already *are* those images. The debt is about deployments; the deployment path is the k8s manifests.

**The application image.** `ghcr.io/…/squamed-core:latest` cannot be pinned before the build exists. The honest fix is a deploy step that stamps the digest CI just built into the overlay (`kustomize images:` with a digest) — that belongs to the deploy pipeline, which is under the owner's uncommitted edits, so I did not touch it.

Both omissions are recorded in the section report rather than left implicit.
