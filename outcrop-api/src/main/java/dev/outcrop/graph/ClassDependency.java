package dev.outcrop.graph;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "class_dependency")
public class ClassDependency {

	@Id
	private UUID id;

	@Column(name = "analysis_id", nullable = false)
	private UUID analysisId;

	@Column(name = "from_class_id", nullable = false)
	private UUID fromClassId;

	@Column(name = "to_class_id", nullable = false)
	private UUID toClassId;

	protected ClassDependency() {
	}

	ClassDependency(UUID analysisId, UUID fromClassId, UUID toClassId) {
		this.id = UUID.randomUUID();
		this.analysisId = analysisId;
		this.fromClassId = fromClassId;
		this.toClassId = toClassId;
	}

	public UUID getId() {
		return id;
	}

	public UUID getAnalysisId() {
		return analysisId;
	}

	public UUID getFromClassId() {
		return fromClassId;
	}

	public UUID getToClassId() {
		return toClassId;
	}

}
