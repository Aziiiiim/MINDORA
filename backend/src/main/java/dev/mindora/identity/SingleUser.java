package dev.mindora.identity;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Mindora has a single user and no authentication yet (ADR 0006): every request acts for the user
 * created by the database migration.
 */
@Component
class SingleUser implements CurrentUser {

	/** Created by {@code V3__create_app_user_and_lesson_progress.sql}. */
	static final UUID OWNER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	@Override
	public UUID id() {
		return OWNER_ID;
	}

}
