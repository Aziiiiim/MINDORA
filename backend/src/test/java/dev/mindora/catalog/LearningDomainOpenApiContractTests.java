package dev.mindora.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.mindora.TestcontainersConfiguration;

/**
 * Guards the published OpenAPI contract, from which the frontend's TypeScript types are generated.
 * A change here means the frontend client must be regenerated ({@code npm run generate:api}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LearningDomainOpenApiContractTests {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void documentsCreationAsCreatedWithJsonBody() {
		assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.paths['/api/domains'].post.responses['201'].content['application/json']")
			.isNotNull();
	}

	@Test
	void documentsEveryResponsePropertyAsRequiredAndOnlyDescriptionAsNullable() {
		var schema = assertThat(mvc.get().uri("/v3/api-docs")).bodyJson();

		schema.extractingPath("$.components.schemas.LearningDomainResponse.required")
			.asArray()
			.containsExactlyInAnyOrder("id", "slug", "name", "description", "createdAt");
		schema.extractingPath("$.components.schemas.LearningDomainResponse.properties.description.type")
			.asArray()
			.containsExactlyInAnyOrder("string", "null");
		schema.extractingPath("$.components.schemas.LearningDomainResponse.properties.name.type")
			.isEqualTo("string");
	}

}
