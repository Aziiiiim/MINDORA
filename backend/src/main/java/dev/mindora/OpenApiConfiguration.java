package dev.mindora;

import java.util.ArrayList;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * API documentation conventions, from which the frontend's TypeScript types are generated.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

	/**
	 * Every property of a {@code *Response} schema is always present in the JSON, so it is marked
	 * required; a property that can be null says so explicitly with {@code @Schema(types = {..., "null"})}.
	 * Without this, every generated TypeScript field would be optional.
	 */
	@Bean
	OpenApiCustomizer responsePropertiesAreRequired() {
		return openApi -> openApi.getComponents().getSchemas().forEach((name, schema) -> {
			if (name.endsWith("Response") && schema.getProperties() != null) {
				schema.setRequired(new ArrayList<>(schema.getProperties().keySet()));
			}
		});
	}

}
