package dev.outcrop.graph;

import dev.outcrop.source.SourceClass;
import dev.outcrop.source.SourceClassRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GraphService {

	private final SourceClassRepository sourceClasses;

	private final ClassDependencyRepository dependencies;

	GraphService(SourceClassRepository sourceClasses, ClassDependencyRepository dependencies) {
		this.sourceClasses = sourceClasses;
		this.dependencies = dependencies;
	}

	@Transactional(readOnly = true)
	public GraphResponse graphOf(UUID analysisId) {
		List<GraphResponse.Node> nodes = sourceClasses.findAllByAnalysisId(analysisId).stream()
				.map(this::toNode)
				.toList();
		List<GraphResponse.Edge> edges = dependencies.findAllByAnalysisId(analysisId).stream()
				.map(dependency -> new GraphResponse.Edge(dependency.getFromClassId(), dependency.getToClassId()))
				.toList();
		return new GraphResponse(nodes, edges);
	}

	private GraphResponse.Node toNode(SourceClass sourceClass) {
		return new GraphResponse.Node(sourceClass.getId(), sourceClass.qualifiedName(),
				sourceClass.getSimpleName(), sourceClass.getPackageName(), sourceClass.getKind(),
				sourceClass.getFilePath(), sourceClass.getAnnotations());
	}

}
