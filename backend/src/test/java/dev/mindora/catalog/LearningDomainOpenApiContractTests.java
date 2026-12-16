package dev.mindora.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import dev.mindora.IntegrationTest;

/**
 * Guards the published OpenAPI contract, from which the frontend's TypeScript types are generated.
 * A change here means the frontend client must be regenerated ({@code npm run generate:api}).
 */
@IntegrationTest
class LearningDomainOpenApiContractTests {

	@Autowired
	private MockMvcTester mvc;

	@Test
	void documentsResponsesAsJson() {
		assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.paths['/api/domains/{slug}'].get.responses['200'].content['application/json']")
			.isNotNull();
	}

	@Test
	void marksEveryResponsePropertyAsRequired() {
		var schemas = assertThat(mvc.get().uri("/v3/api-docs")).bodyJson();

		schemas.extractingPath("$.components.schemas.LearningDomainDetailResponse.required")
			.asArray()
			.containsExactlyInAnyOrder("slug", "name", "description", "paths");
		schemas.extractingPath("$.components.schemas.PathStepResponse.required")
			.asArray()
			.containsExactlyInAnyOrder("type", "id", "title", "cardCount");
	}

	@Test
	void marksOnlyOptionalValuesAsNullable() {
		var schemas = assertThat(mvc.get().uri("/v3/api-docs")).bodyJson();

		schemas.extractingPath("$.components.schemas.LearningDomainResponse.properties.description.type")
			.asArray()
			.containsExactlyInAnyOrder("string", "null");
		schemas.extractingPath("$.components.schemas.PathStepResponse.properties.cardCount.type")
			.asArray()
			.containsExactlyInAnyOrder("integer", "null");
		schemas.extractingPath("$.components.schemas.PathStepResponse.properties.title.type").isEqualTo("string");
	}

	@Test
	void writesNullableReferencesSoThatGeneratorsSeeThem() {
		var card = assertThat(mvc.get().uri("/v3/api-docs")).bodyJson()
			.extractingPath("$.components.schemas.ReviewSessionResponse.properties.card")
			.convertTo(Map.class);

		card.isEqualTo(Map.of("anyOf",
				List.of(Map.of("$ref", "#/components/schemas/ReviewCardResponse"), Map.of("type", "null"))));
	}

}
