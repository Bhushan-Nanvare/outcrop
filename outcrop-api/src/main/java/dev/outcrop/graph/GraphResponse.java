package dev.outcrop.graph;

import dev.outcrop.parse.ClassKind;
import java.util.List;
import java.util.UUID;

public record GraphResponse(List<Node> nodes, List<Edge> edges) {

	public record Node(UUID id, String qualifiedName, String simpleName, String packageName, ClassKind kind,
			String filePath, List<String> annotations) {
	}

	public record Edge(UUID from, UUID to) {
	}

}
