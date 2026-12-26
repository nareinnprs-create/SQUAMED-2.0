package com.squamed.core.canvasdesign.repository

import com.squamed.core.canvasdesign.domain.CanvasDesignEdge
import com.squamed.core.canvasdesign.domain.CanvasDesignNode
import com.squamed.core.canvasdesign.domain.CanvasDesignProject
import com.squamed.core.canvasdesign.domain.CanvasDesignPublish
import com.squamed.core.canvasdesign.domain.CanvasDesignSnapshot
import com.squamed.core.canvasdesign.domain.CanvasDesignValidation
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface CanvasDesignProjectRepository : JpaRepository<CanvasDesignProject, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CanvasDesignProject>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CanvasDesignProject?
}

interface CanvasDesignNodeRepository : JpaRepository<CanvasDesignNode, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CanvasDesignNode>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CanvasDesignNode?
}

interface CanvasDesignEdgeRepository : JpaRepository<CanvasDesignEdge, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CanvasDesignEdge>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CanvasDesignEdge?
}

interface CanvasDesignValidationRepository : JpaRepository<CanvasDesignValidation, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<CanvasDesignValidation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CanvasDesignValidation?
}

interface CanvasDesignSnapshotRepository : JpaRepository<CanvasDesignSnapshot, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CanvasDesignSnapshot>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CanvasDesignSnapshot?
}

interface CanvasDesignPublishRepository : JpaRepository<CanvasDesignPublish, UUID> {
  fun findByHospitalIdOrderByPublishedAtDesc(hospitalId: UUID): List<CanvasDesignPublish>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CanvasDesignPublish?
}
