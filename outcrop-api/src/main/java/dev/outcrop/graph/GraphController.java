package dev.outcrop.graph;

import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analyses/{analysisId}/graph")
class GraphController {

	private final GraphService service;

	GraphController(GraphService service) {
		this.service = service;
	}

	@GetMapping
	GraphResponse get(@PathVariable UUID analysisId) {
		return service.graphOf(analysisId);
	}

}
