package dev.mindora.catalog;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import dev.mindora.catalog.content.ContentReader;

/**
 * Imports the content directory when the application starts. Invalid content stops the startup
 * with the list of problems: running on half-imported content would be worse.
 */
@Component
class ContentImportRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(ContentImportRunner.class);

	private final ContentProperties properties;

	private final ContentReader reader;

	private final ContentImporter importer;

	ContentImportRunner(ContentProperties properties, ContentReader reader, ContentImporter importer) {
		this.properties = properties;
		this.reader = reader;
		this.importer = importer;
	}

	@Override
	public void run(ApplicationArguments args) {
		Path directory = properties.directory();
		if (directory == null || !Files.isDirectory(directory)) {
			// Never archive everything because a path is wrong: leave the database untouched.
			log.warn("Content directory '{}' not found: nothing imported. Set 'mindora.content.dir' to the content repository.",
					directory == null ? null : directory.toAbsolutePath().normalize());
			return;
		}
		var report = importer.importContent(reader.read(directory));
		log.info("Imported content from '{}': {} domain(s), {} lesson(s), {} deck(s), {} card(s); {} item(s) archived.",
				directory.toAbsolutePath().normalize(), report.domains(), report.lessons(), report.decks(), report.cards(),
				report.archived());
	}

	/**
	 * Where the content repository lives, absolute or relative to the backend's working directory.
	 * Bound as a string: Spring would otherwise resolve a {@code Path} as a classpath resource.
	 */
	@ConfigurationProperties("mindora.content")
	record ContentProperties(String dir) {

		Path directory() {
			return dir == null || dir.isBlank() ? null : Path.of(dir);
		}

	}

}
