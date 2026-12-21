package dev.mindora.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.mindora.IntegrationTest;

/** V10 turns past answers into card statuses, without losing any. Runs in a schema of its own. */
@IntegrationTest
class ReviewMigrationTests {

	private static final String SCHEMA = "review_migration";

	@Autowired
	private DataSource dataSource;

	@Autowired
	private JdbcTemplate jdbc;

	private UUID user;

	private UUID deck;

	@BeforeEach
	void migrateToThePreviousVersion() {
		dropSchema();
		flyway("9").migrate();
		user = jdbc.queryForObject("select id from review_migration.app_user", UUID.class);
		UUID domain = UUID.randomUUID();
		deck = UUID.randomUUID();
		jdbc.update("insert into review_migration.learning_domain (id, slug, name, created_at) values (?, 'd', 'D', now())",
				domain);
		jdbc.update("insert into review_migration.deck (id, domain_id, external_id, title, directions) values (?, ?, 'k', 'K', 'BOTH')",
				deck, domain);
	}

	@AfterEach
	void dropSchema() {
		jdbc.execute("drop schema if exists review_migration cascade");
	}

	@Test
	void keepsEveryAnswerAndStartsFromTheLastOne() {
		UUID forgotten = card(0);
		UUID hard = card(1);
		UUID easy = card(2);
		UUID practisedSince = card(3);
		UUID unseen = card(4);
		answer("review_log", "reviewed_at", forgotten, "GOOD", 1);
		answer("review_log", "reviewed_at", forgotten, "AGAIN", 2);
		answer("review_log", "reviewed_at", hard, "HARD", 1);
		answer("review_log", "reviewed_at", easy, "EASY", 1);
		answer("review_log", "reviewed_at", practisedSince, "AGAIN", 1);
		answer("practice_log", "practised_at", practisedSince, "GOOD", 2);

		flyway("10").migrate();

		assertThat(jdbc.queryForObject("select count(*) from review_migration.review_log", Integer.class)).isEqualTo(6);
		assertThat(status(forgotten)).isEqualTo("NOT_KNOWN");
		assertThat(status(hard)).isEqualTo("HARD");
		assertThat(status(easy)).isEqualTo("KNOWN");
		assertThat(status(practisedSince)).isEqualTo("KNOWN");
		assertThat(jdbc.queryForObject("select count(*) from review_migration.card_state where card_id = ?",
				Integer.class, unseen))
			.isZero();
	}

	private Flyway flyway(String target) {
		return Flyway.configure().dataSource(dataSource).schemas(SCHEMA).target(target).load();
	}

	private UUID card(int position) {
		UUID id = UUID.randomUUID();
		jdbc.update("insert into review_migration.card (id, deck_id, external_id, position, front, back) values (?, ?, ?, ?, 'f', 'b')",
				id, deck, "c" + position, position);
		return id;
	}

	private void answer(String table, String timeColumn, UUID card, String rating, int day) {
		jdbc.update("insert into review_migration.%s (id, user_id, card_id, direction, rating, %s) values (?, ?, ?, 'FORWARD', ?, timestamptz '2026-03-01 09:00Z' + ? * interval '1 day')"
			.formatted(table, timeColumn), UUID.randomUUID(), user, card, rating, day);
	}

	private String status(UUID card) {
		Map<String, Object> row = jdbc.queryForMap("select status from review_migration.card_state where card_id = ?",
				card);
		return (String) row.get("status");
	}

}
