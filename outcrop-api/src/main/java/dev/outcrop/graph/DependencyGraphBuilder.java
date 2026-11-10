package dev.outcrop.graph;

import dev.outcrop.source.SourceClass;
import dev.outcrop.source.SourceClassRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DependencyGraphBuilder {

	private final SourceClassRepository sourceClasses;

	private final ClassDependencyRepository dependencies;

	DependencyGraphBuilder(SourceClassRepository sourceClasses, ClassDependencyRepository dependencies) {
		this.sourceClasses = sourceClasses;
		this.dependencies = dependencies;
	}

	@Transactional
	public int build(UUID analysisId) {
		List<SourceClass> classes = sourceClasses.findAllByAnalysisId(analysisId);
		Map<String, SourceClass> byQualifiedName = new HashMap<>();
		for (SourceClass sourceClass : classes) {
			byQualifiedName.putIfAbsent(sourceClass.qualifiedName(), sourceClass);
		}

		Set<Edge> edges = new HashSet<>();
		for (SourceClass from : classes) {
			Map<String, String> importsBySimpleName = importsBySimpleName(from);
			for (String reference : from.getReferences()) {
				SourceClass to = resolve(reference, from, importsBySimpleName, byQualifiedName);
				if (to != null && !to.getId().equals(from.getId())) {
					edges.add(new Edge(from.getId(), to.getId()));
				}
			}
		}

		List<ClassDependency> saved = new ArrayList<>();
		for (Edge edge : edges) {
			saved.add(new ClassDependency(analysisId, edge.from(), edge.to()));
		}
		dependencies.saveAll(saved);
		return saved.size();
	}

	private Map<String, String> importsBySimpleName(SourceClass sourceClass) {
		Map<String, String> bySimpleName = new HashMap<>();
		for (String imported : sourceClass.getImports()) {
			int lastDot = imported.lastIndexOf('.');
			if (lastDot > 0) {
				bySimpleName.putIfAbsent(imported.substring(lastDot + 1), imported);
			}
		}
		return bySimpleName;
	}

	private SourceClass resolve(String reference, SourceClass from, Map<String, String> importsBySimpleName,
			Map<String, SourceClass> byQualifiedName) {
		String imported = importsBySimpleName.get(reference);
		if (imported != null) {
			return byQualifiedName.get(imported);
		}
		String samePackage = from.getPackageName().isEmpty() ? reference
				: from.getPackageName() + "." + reference;
		return byQualifiedName.get(samePackage);
	}

	private record Edge(UUID from, UUID to) {
	}

}
