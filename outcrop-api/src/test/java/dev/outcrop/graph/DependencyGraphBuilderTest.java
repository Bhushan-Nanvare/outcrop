package dev.outcrop.graph;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import dev.outcrop.parse.ClassKind;
import dev.outcrop.parse.ParsedSources.ParsedClass;
import dev.outcrop.source.SourceClass;
import dev.outcrop.source.SourceClassRepository;
import java.util.List;
import java.util.UUID;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DependencyGraphBuilderTest {

	private final UUID analysisId = UUID.randomUUID();

	@Mock
	private SourceClassRepository sourceClasses;

	@Mock
	private ClassDependencyRepository dependencies;

	@Captor
	private ArgumentCaptor<List<ClassDependency>> savedEdges;

	@InjectMocks
	private DependencyGraphBuilder builder;

	@Test
	void resolvesAnImportedClassToAnEdge() {
		SourceClass controller = sourceClass("com.acme.web", "OrderController",
				List.of("com.acme.service.OrderService"), List.of("OrderService"));
		SourceClass service = sourceClass("com.acme.service", "OrderService", List.of(), List.of());
		when(sourceClasses.findAllByAnalysisId(analysisId)).thenReturn(List.of(controller, service));

		int count = builder.build(analysisId);

		assertThat(count).isEqualTo(1);
		assertThat(captured()).containsExactly(Tuple.tuple(controller.getId(), service.getId()));
	}

	@Test
	void resolvesSamePackageReferenceWithoutAnImport() {
		SourceClass service = sourceClass("com.acme", "OrderService", List.of(), List.of("OrderRepository"));
		SourceClass repository = sourceClass("com.acme", "OrderRepository", List.of(), List.of());
		when(sourceClasses.findAllByAnalysisId(analysisId)).thenReturn(List.of(service, repository));

		int count = builder.build(analysisId);

		assertThat(count).isEqualTo(1);
		assertThat(captured()).containsExactly(Tuple.tuple(service.getId(), repository.getId()));
	}

	@Test
	void ignoresReferencesOutsideTheRepository() {
		SourceClass service = sourceClass("com.acme", "OrderService", List.of("java.util.List"),
				List.of("List", "String", "Instant"));
		when(sourceClasses.findAllByAnalysisId(analysisId)).thenReturn(List.of(service));

		assertThat(builder.build(analysisId)).isZero();
	}

	@Test
	void doesNotCreateSelfEdges() {
		SourceClass node = sourceClass("com.acme", "Tree", List.of(), List.of("Tree"));
		when(sourceClasses.findAllByAnalysisId(analysisId)).thenReturn(List.of(node));

		assertThat(builder.build(analysisId)).isZero();
	}

	@Test
	void collapsesRepeatedReferencesIntoOneEdge() {
		SourceClass service = sourceClass("com.acme", "OrderService", List.of(),
				List.of("OrderRepository", "OrderRepository", "OrderRepository"));
		SourceClass repository = sourceClass("com.acme", "OrderRepository", List.of(), List.of());
		when(sourceClasses.findAllByAnalysisId(analysisId)).thenReturn(List.of(service, repository));

		assertThat(builder.build(analysisId)).isEqualTo(1);
	}

	private List<Tuple> captured() {
		org.mockito.Mockito.verify(dependencies).saveAll(savedEdges.capture());
		return savedEdges.getValue().stream()
				.map(edge -> Tuple.tuple(edge.getFromClassId(), edge.getToClassId()))
				.toList();
	}

	private SourceClass sourceClass(String packageName, String simpleName, List<String> imports,
			List<String> references) {
		return SourceClass.from(analysisId, new ParsedClass(packageName, simpleName, ClassKind.CLASS,
				packageName.replace('.', '/') + "/" + simpleName + ".java", List.of(), imports, references,
				List.of()));
	}

}
