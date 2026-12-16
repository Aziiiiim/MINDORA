package dev.mindora.catalog;

import java.nio.file.Path;

import org.springframework.jdbc.core.JdbcTemplate;

import dev.mindora.IntegrationTest;
import dev.mindora.catalog.content.ContentReader;

/** Puts the catalog in a known state before each integration test. */
final class CatalogTestData {

	private CatalogTestData() {
	}

	static void clear(JdbcTemplate jdbc) {
		jdbc.execute("truncate table path_item, path_module, learning_path, card, deck, lesson, learning_domain");
	}

	static void importExampleContent(JdbcTemplate jdbc, ContentReader reader, ContentImporter importer) {
		clear(jdbc);
		importer.importContent(reader.read(Path.of(IntegrationTest.EXAMPLE_CONTENT)));
	}

}
