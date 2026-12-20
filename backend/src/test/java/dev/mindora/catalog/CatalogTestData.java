package dev.mindora.catalog;

import java.nio.file.Path;

import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.mindora.IntegrationTest;
import dev.mindora.catalog.content.ContentReader;

/**
 * Puts the catalog in a known state before each integration test. Public so that tests of other
 * modules can use it, while the importer itself stays internal to the catalog.
 */
public final class CatalogTestData {

	private CatalogTestData() {
	}

	/** Empties the catalog and the learner state (progress, reviews, activity); keeps the user. */
	public static void clear(JdbcTemplate jdbc) {
		jdbc.execute("truncate table path_item, path_module, learning_path, card, deck, lesson, learning_domain cascade");
		// Activity references cards, lessons and decks without foreign keys: an append-only log outlives them.
		jdbc.execute("truncate table activity_event");
	}

	/** Leaves exactly the repository's example content in the catalog, with no learner state. */
	public static void resetToExampleContent(JdbcTemplate jdbc, ApplicationContext context) {
		clear(jdbc);
		importExampleContent(context);
	}

	/** Imports the example content over what is already there, as a restart of the application would. */
	public static void importExampleContent(ApplicationContext context) {
		ContentReader reader = context.getBean(ContentReader.class);
		context.getBean(ContentImporter.class).importContent(reader.read(Path.of(IntegrationTest.EXAMPLE_CONTENT)));
	}

}
