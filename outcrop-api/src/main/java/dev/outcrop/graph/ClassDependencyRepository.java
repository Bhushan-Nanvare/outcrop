package dev.outcrop.graph;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassDependencyRepository extends JpaRepository<ClassDependency, UUID> {

	List<ClassDependency> findAllByAnalysisId(UUID analysisId);

}
