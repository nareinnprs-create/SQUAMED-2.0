07.06 was gated on the vendor's indoor-map format (`exp:E12`). The importer is now built against a **documented shape**, so the vendor's export becomes a converter rather than a code change.

## What is built

`POST /api/v1/kiosk/map/campuses/{id}/import`:

```json
{ "nodes": [{ "code": "ENTRY", "name": "Main entrance", "nodeType": "ENTRANCE", "floor": "G", "x": 0, "y": 0 }],
  "edges": [{ "from": "ENTRY", "to": "LIFT-A", "distanceM": 10, "accessible": true }] }
```

| Property | How |
|---|---|
| Idempotent | Nodes keyed by `code` within the campus, edges by their `(from, to)` pair — re-importing the same file updates in place and creates nothing |
| No dangling edges | An edge naming an undefined node is `MAP_IMPORT_EDGE_NODE_UNKNOWN`, not a row pointing at nothing |
| No silent overwrite | The same code twice in one file is a 400, not last-wins |

Idempotency is the point: a vendor export that fails halfway must be re-runnable without producing a duplicate graph.

## Tests

`wayfindingImportCoverage`: first import creates 3 nodes + 2 edges; the identical re-import creates 0 and updates 3; a dangling edge is refused with the reason code.

## What this does not include

The vendor's actual file layout (`exp:E12`). When it arrives it becomes a converter into this shape — the graph, the idempotency and the route resolution do not change. Section stays at **SECTION REVIEW** for that converter.

Full chain: see CI on this PR.
