package dev.mindora.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.mindora.IntegrationTest;
import dev.mindora.catalog.content.ContentSnapshot;
import dev.mindora.catalog.content.ContentSnapshot.CardContent;
import dev.mindora.catalog.content.ContentSnapshot.DeckContent;
import dev.mindora.catalog.content.ContentSnapshot.DomainContent;
import dev.mindora.catalog.content.ContentSnapshot.ItemRef;
import dev.mindora.catalog.content.ContentSnapshot.ItemType;
import dev.mindora.catalog.content.ContentSnapshot.LessonContent;
import dev.mindora.catalog.content.ContentSnapshot.ModuleContent;
import dev.mindora.catalog.content.ContentSnapshot.PathContent;
import dev.mindora.catalog.content.ReviewDirections;

@IntegrationTest
class ContentImporterIntegrationTests {

	@Autowired
	private ContentImporter importer;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void clearCatalog() {
		CatalogTestData.clear(jdbc);
	}

	@Test
	void importsAWholeDomain() {
		importer.importContent(snapshot(domain(List.of(card("halo", "Halo"), card("hai", "Hai")))));

		assertThat(jdbc.queryForObject("select name from learning_domain where slug = 'lang'", String.class))
			.isEqualTo("Language");
		assertThat(activeCards()).containsExactly("halo", "hai");
		assertThat(jdbc.queryForList("select title from path_module order by position", String.class))
			.containsExactly("Module one");
		assertThat(jdbc.queryForObject("select count(*) from path_item", Integer.class)).isEqualTo(2);
	}

	@Test
	void importingTheSameContentTwiceChangesNothing() {
		ContentSnapshot snapshot = snapshot(domain(List.of(card("halo", "Halo"))));
		importer.importContent(snapshot);
		List<String> cardIds = jdbc.queryForList("select id::text from card", String.class);

		var report = importer.importContent(snapshot);

		assertThat(jdbc.queryForList("select id::text from card", String.class)).isEqualTo(cardIds);
		assertThat(jdbc.queryForObject("select count(*) from path_item", Integer.class)).isEqualTo(2);
		assertThat(report.archived()).isZero();
	}

	@Test
	void updatesContentInPlaceSoThatItsIdentityIsKept() {
		importer.importContent(snapshot(domain(List.of(card("halo", "Halo")))));
		String cardId = jdbc.queryForObject("select id::text from card where external_id = 'halo'", String.class);

		importer.importContent(snapshot(domain(List.of(card("halo", "Halo!")))));

		assertThat(jdbc.queryForMap("select id::text as id, front from card where external_id = 'halo'"))
			.containsEntry("id", cardId)
			.containsEntry("front", "Halo!");
	}

	@Test
	void archivesCardsRemovedFromTheFilesAndRestoresThemWhenTheyComeBack() {
		importer.importContent(snapshot(domain(List.of(card("halo", "Halo"), card("hai", "Hai")))));

		var report = importer.importContent(snapshot(domain(List.of(card("halo", "Halo")))));

		assertThat(report.archived()).isEqualTo(1);
		assertThat(activeCards()).containsExactly("halo");
		assertThat(jdbc.queryForObject("select count(*) from card", Integer.class)).isEqualTo(2);

		importer.importContent(snapshot(domain(List.of(card("halo", "Halo"), card("hai", "Hai")))));

		assertThat(activeCards()).containsExactly("halo", "hai");
	}

	@Test
	void archivesDomainsRemovedFromTheFiles() {
		importer.importContent(snapshot(domain(List.of(card("halo", "Halo")))));

		importer.importContent(new ContentSnapshot(List.of()));

		assertThat(jdbc.queryForObject("select archived_at is not null from learning_domain where slug = 'lang'",
				Boolean.class))
			.isTrue();
	}

	@Test
	void rebuildsThePathStructureWhenModulesAreReorganized() {
		importer.importContent(snapshot(domain(List.of(card("halo", "Halo")))));
		DomainContent reorganized = new DomainContent("lang", "Language", null,
				new PathContent("main", "Main path", null,
						List.of(new ModuleContent("m0", "Module zero", List.of(new ItemRef(ItemType.DECK, "basics"))),
								new ModuleContent("m1", "Module one",
										List.of(new ItemRef(ItemType.LESSON, "intro"))))),
				List.of(new LessonContent("intro", "Introduction", "Body")),
				List.of(new DeckContent("basics", "Basics", ReviewDirections.BOTH, List.of(card("halo", "Halo")))));

		importer.importContent(new ContentSnapshot(List.of(reorganized)));

		assertThat(jdbc.queryForList("select title from path_module order by position", String.class))
			.containsExactly("Module zero", "Module one");
		assertThat(jdbc.queryForObject("select count(*) from path_item", Integer.class)).isEqualTo(2);
	}

	private List<String> activeCards() {
		return jdbc.queryForList("select external_id from card where archived_at is null order by position",
				String.class);
	}

	private static ContentSnapshot snapshot(DomainContent... domains) {
		return new ContentSnapshot(new ArrayList<>(List.of(domains)));
	}

	private static DomainContent domain(List<CardContent> cards) {
		return new DomainContent("lang", "Language", null,
				new PathContent("main", "Main path", null,
						List.of(new ModuleContent("m1", "Module one",
								List.of(new ItemRef(ItemType.LESSON, "intro"), new ItemRef(ItemType.DECK, "basics"))))),
				List.of(new LessonContent("intro", "Introduction", "Body")),
				List.of(new DeckContent("basics", "Basics", ReviewDirections.BOTH, cards)));
	}

	private static CardContent card(String id, String front) {
		return new CardContent(id, front, "back of " + id, null);
	}

}
