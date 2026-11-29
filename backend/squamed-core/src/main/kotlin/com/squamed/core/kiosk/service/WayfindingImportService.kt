package com.squamed.core.kiosk.service

import com.squamed.core.kiosk.domain.KioskMapEdge
import com.squamed.core.kiosk.domain.KioskMapNode
import com.squamed.core.kiosk.repository.KioskCampusRepository
import com.squamed.core.kiosk.repository.KioskMapEdgeRepository
import com.squamed.core.kiosk.repository.KioskMapNodeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

data class MapNodeInput(
  val code: String,
  val name: String,
  val nodeType: String? = null,
  val floor: String? = null,
  val x: BigDecimal? = null,
  val y: BigDecimal? = null,
)

data class MapEdgeInput(
  val from: String,
  val to: String,
  val distanceM: BigDecimal,
  val accessible: Boolean? = null,
  val bidirectional: Boolean? = null,
)

data class MapImportRequest(
  val nodes: List<MapNodeInput>,
  val edges: List<MapEdgeInput> = emptyList(),
)

data class MapImportResult(
  val nodesCreated: Int,
  val nodesUpdated: Int,
  val edgesCreated: Int,
  val edgesUpdated: Int,
)

/**
 * 07.06: a mapping-driven importer, so a vendor export becomes data rather than a code change.
 * Nodes are keyed by `code` within a campus and edges by their (from, to) pair, so re-importing the
 * same file updates instead of duplicating - the property that makes a re-run safe.
 *
 * The vendor's own file layout is `exp:E12`; this accepts the documented shape and the vendor's
 * mapping is a converter on top of it.
 */
@Service
class WayfindingImportService(
  private val campusRepository: KioskCampusRepository,
  private val nodeRepository: KioskMapNodeRepository,
  private val edgeRepository: KioskMapEdgeRepository,
) {
  @Transactional
  fun import(
    hospitalId: UUID,
    campusId: UUID,
    request: MapImportRequest,
    actorId: UUID?,
  ): MapImportResult {
    val campus = campusRepository.findByIdAndHospitalId(campusId, hospitalId) ?: throw IllegalArgumentException("CAMPUS_NOT_FOUND")
    require(request.nodes.isNotEmpty()) { "MAP_IMPORT_NODES_REQUIRED" }
    require(
      request.nodes
        .map { it.code }
        .toSet()
        .size == request.nodes.size,
    ) { "MAP_IMPORT_DUPLICATE_NODE_CODE" }

    var nodesCreated = 0
    var nodesUpdated = 0
    val byCode = mutableMapOf<String, KioskMapNode>()
    request.nodes.forEach { input ->
      require(input.code.isNotBlank() && input.name.isNotBlank()) { "MAP_IMPORT_NODE_INCOMPLETE: ${input.code}" }
      val existing = nodeRepository.findByCampusIdAndCode(campusId, input.code)
      val node =
        existing ?: KioskMapNode(
          hospitalId = hospitalId,
          campusId = campusId,
          code = input.code,
          name = input.name,
        ).also { it.createdBy = actorId }
      node.name = input.name
      input.nodeType?.let { node.nodeType = it.uppercase() }
      node.floor = input.floor ?: node.floor
      node.x = input.x ?: node.x
      node.y = input.y ?: node.y
      node.updatedBy = actorId
      val saved = nodeRepository.save(node)
      if (existing == null) nodesCreated++ else nodesUpdated++
      byCode[input.code] = saved
    }

    var edgesCreated = 0
    var edgesUpdated = 0
    request.edges.forEach { input ->
      val from = byCode[input.from] ?: nodeRepository.findByCampusIdAndCode(campusId, input.from)
      val to = byCode[input.to] ?: nodeRepository.findByCampusIdAndCode(campusId, input.to)
      require(from != null && to != null) { "MAP_IMPORT_EDGE_NODE_UNKNOWN: ${input.from}->${input.to}" }
      require(input.distanceM.signum() > 0) { "MAP_IMPORT_EDGE_DISTANCE_INVALID: ${input.from}->${input.to}" }
      val existing = edgeRepository.findByCampusIdAndFromNodeIdAndToNodeId(campusId, from.id!!, to.id!!)
      val edge =
        existing ?: KioskMapEdge(
          hospitalId = hospitalId,
          campusId = campusId,
          fromNodeId = from.id!!,
          toNodeId = to.id!!,
          distanceM = input.distanceM,
        ).also { it.createdBy = actorId }
      edge.distanceM = input.distanceM
      input.accessible?.let { edge.accessible = it }
      input.bidirectional?.let { edge.bidirectional = it }
      edge.updatedBy = actorId
      edgeRepository.save(edge)
      if (existing == null) edgesCreated++ else edgesUpdated++
    }

    return MapImportResult(nodesCreated, nodesUpdated, edgesCreated, edgesUpdated)
  }
}
