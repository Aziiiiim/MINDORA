package dev.mindora;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.media.Schema;

/**
 * API documentation conventions, from which the frontend's TypeScript types are generated.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

	/**
	 * Every property of a {@code *Response} schema is always present in the JSON, so it is marked
	 * required; a property that can be null says so explicitly with {@code @Schema(types = {..., "null"})}.
	 * Without this, every generated TypeScript field would be optional.
	 * <p>
	 * A nullable reference to another schema is rewritten as {@code anyOf: [{$ref}, {type: null}]}:
	 * tools ignore a {@code type} written next to a {@code $ref}.
	 */
	@Bean
	OpenApiCustomizer responsePropertiesAreRequired() {
		return openApi -> openApi.getComponents().getSchemas().forEach((name, schema) -> {
			if (name.endsWith("Response") && schema.getProperties() != null) {
				schema.setRequired(new ArrayList<>(schema.getProperties().keySet()));
				rewriteNullableReferences(schema.getProperties());
			}
		});
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private static void rewriteNullableReferences(Map<String, Schema> properties) {
		properties.replaceAll((property, schema) -> {
			if (schema.get$ref() == null || schema.getTypes() == null || !schema.getTypes().contains("null")) {
				return schema;
			}
			return new Schema<>().anyOf(List.of(new Schema<>().$ref(schema.get$ref()), new Schema<>().types(
					new LinkedHashSet<>(List.of("null")))));
		});
	}

}
